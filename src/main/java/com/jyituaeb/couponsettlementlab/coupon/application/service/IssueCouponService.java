package com.jyituaeb.couponsettlementlab.coupon.application.service;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.IssueCouponCommand;
import com.jyituaeb.couponsettlementlab.coupon.application.dto.IssueCouponResult;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.IssueCouponUseCase;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponEventPort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponIssuePort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponStockPort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementClientPort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementTaskPort;
import com.jyituaeb.couponsettlementlab.coupon.domain.CouponEvent;
import com.jyituaeb.couponsettlementlab.coupon.domain.CouponIssue;
import com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * [애플리케이션 서비스 - 선착순 쿠폰 발급 서비스]
 * 목적: IssueCouponUseCase(인바운드 포트)를 구현해 쿠폰 발급의 전체 업무 흐름 조율
 * 역할:
 *  1) 멱등성 키 및 (이벤트 ID, 사용자 ID) 기준 중복 요청 선제 방어
 *  2) 동시성 제어 전략(REDIS_ATOMIC / PESSIMISTIC_LOCK) 분기 및 잔여 수량 차감
 *  3) 발급 내역(CouponIssue) 영속화
 *  4) 후속 정산 작업(SettlementTask) 생성 및 외부 연동 시도(실패 시 재시도 대상으로 분리 기록)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IssueCouponService implements IssueCouponUseCase {

    private static final String STRATEGY_REDIS_ATOMIC = "REDIS_ATOMIC";
    private static final String STRATEGY_PESSIMISTIC_LOCK = "PESSIMISTIC_LOCK";
    private static final String DEFAULT_SETTLEMENT_TASK_TYPE = "SETTLEMENT_SYNC";
    private static final Duration IDEMPOTENCY_TTL = Duration.ofHours(24);
    private static final int MAX_RETRY_COUNT = 3;

    private final CouponEventPort couponEventPort;
    private final CouponIssuePort couponIssuePort;
    private final CouponStockPort couponStockPort;
    private final SettlementTaskPort settlementTaskPort;
    private final SettlementClientPort settlementClientPort;

    @Override
    @Transactional
    public IssueCouponResult issue(IssueCouponCommand command) {
        LocalDateTime now = LocalDateTime.now();

        // 1-1. 동일 idempotencyKey로 이미 처리된 발급 이력이 있으면 신규 차감 없이 기존 결과 반환 (멱등성 보장)
        Optional<CouponIssue> existingByKey = couponIssuePort.findByIdempotencyKey(command.idempotencyKey());
        if (existingByKey.isPresent()) {
            CouponIssue existing = existingByKey.get();
            int remaining = couponEventPort.findById(existing.getCouponEventId())
                    .map(CouponEvent::getRemainingQuantity)
                    .orElse(0);
            return IssueCouponResult.from(existing, remaining, true);
        }

        // 1-2. 동일 이벤트에 대해 같은 사용자가 이미 발급받은 이력이 있는지 확인
        Optional<CouponIssue> existingByUser = couponIssuePort.findByCouponEventIdAndUserId(
                command.couponEventId(), command.userId()
        );
        if (existingByUser.isPresent()) {
            CouponIssue existing = existingByUser.get();
            int remaining = couponEventPort.findById(existing.getCouponEventId())
                    .map(CouponEvent::getRemainingQuantity)
                    .orElse(0);
            return IssueCouponResult.from(existing, remaining, true);
        }

        // Redis에 요청 멱등성 키 진행 상태를 TTL과 함께 등록
        couponStockPort.tryAcquireIdempotencyKey(command.idempotencyKey(), "IN_PROGRESS", IDEMPOTENCY_TTL);

        // 2. 동시성 제어 전략에 따라 쿠폰 이벤트 조회 및 잔여 수량 차감
        CouponEvent event;
        int remainingAfterIssue;

        if (STRATEGY_REDIS_ATOMIC.equalsIgnoreCase(command.strategy())) {
            // [전략 A: REDIS_ATOMIC] Redis 원자적 차감(decrement)으로 선착순 수량 경합 제어
            event = couponEventPort.findById(command.couponEventId())
                    .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 쿠폰 이벤트입니다: " + command.couponEventId()));

            if (!event.isIssuableAt(now)) {
                throw new IllegalStateException("현재 발급 가능한 쿠폰 이벤트 상태가 아닙니다: " + event.getStatus());
            }

            int decrementedRemaining = couponStockPort.tryDecrementStock(command.couponEventId(), 1)
                    .orElseThrow(() -> new IllegalStateException("쿠폰 재고가 소진되었거나 Redis 재고가 초기화되지 않았습니다."));

            try {
                event.decreaseRemainingQuantity(1, now);
                couponEventPort.save(event);
            } catch (RuntimeException ex) {
                // DB 반영 중 예외가 발생하면 먼저 차감한 Redis 재고를 보상 복구
                couponStockPort.restoreStock(command.couponEventId(), 1);
                throw ex;
            }
            remainingAfterIssue = decrementedRemaining;

        } else if (STRATEGY_PESSIMISTIC_LOCK.equalsIgnoreCase(command.strategy())) {
            // [전략 B: PESSIMISTIC_LOCK] DB 행 배타 잠금(SELECT ... FOR UPDATE)으로 동시성 제어
            event = couponEventPort.findByIdWithLock(command.couponEventId())
                    .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 쿠폰 이벤트입니다: " + command.couponEventId()));

            if (!event.isIssuableAt(now)) {
                throw new IllegalStateException("현재 발급 가능한 쿠폰 이벤트 상태가 아닙니다: " + event.getStatus());
            }

            event.decreaseRemainingQuantity(1, now);
            couponEventPort.save(event);
            remainingAfterIssue = event.getRemainingQuantity();

        } else {
            throw new IllegalArgumentException("지원하지 않는 동시성 제어 전략입니다: " + command.strategy());
        }

        // 3. 발급 내역(CouponIssue) 생성 및 ISSUED 상태로 저장
        CouponIssue issue = CouponIssue.createPending(
                command.couponEventId(),
                command.userId(),
                command.idempotencyKey(),
                command.strategy().toUpperCase(),
                now
        );
        issue.markIssued();
        CouponIssue savedIssue = couponIssuePort.save(issue);

        // 4. 후속 정산 작업(SettlementTask) 생성 및 외부 전송 시도
        // 외부 시스템 장애가 나더라도 쿠폰 발급 자체는 롤백하지 않고 재시도(FAILED/PENDING) 상태로 격리
        SettlementTask task = SettlementTask.createPending(
                savedIssue.getId(),
                DEFAULT_SETTLEMENT_TASK_TYPE,
                now
        );
        SettlementTask savedTask = settlementTaskPort.save(task);

        try {
            savedTask.markProcessing(now);
            settlementClientPort.dispatch(savedTask);
            savedTask.markCompleted(LocalDateTime.now());
        } catch (Exception ex) {
            log.warn("후속 정산 전송 실패 - taskId={}, reason={}", savedTask.getId(), ex.getMessage());
            savedTask.recordFailure(
                    ex.getMessage(),
                    LocalDateTime.now().plusSeconds(10),
                    MAX_RETRY_COUNT,
                    LocalDateTime.now()
            );
        }
        settlementTaskPort.save(savedTask);

        return IssueCouponResult.from(savedIssue, remainingAfterIssue, false);
    }
}