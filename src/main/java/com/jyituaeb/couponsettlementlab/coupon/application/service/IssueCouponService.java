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
 * [애플리케이션 서비스 - 선착순 쿠폰 발급 유스케이스 구현체]
 *
 * 아키텍처 설계 원칙 (Clean Architecture):
 *  - 이 계층(application)은 순수 도메인(domain)과 추상화된 아웃바운드 포트(port.out)에만 의존합니다.
 *  - MySQL(JPA)이나 Redis(Lettuce) 같은 구체적인 외부 기술/예외 클래스는 import하지 않으며,
 *    인프라 구현 변경 시에도 핵심 비즈니스 유스케이스 코드가 수정되지 않도록 격리합니다.
 *
 * 주요 실행 흐름:
 *  1) 멱등성 키 및 (이벤트 ID, 사용자 ID) 기준 중복 요청 선제 방어
 *  2) 동시성 제어 전략(REDIS_ATOMIC / PESSIMISTIC_LOCK) 분기 및 잔여 수량 차감
 *  3) 발급 내역(CouponIssue) 영속화
 *  4) 후속 정산 작업(SettlementTask) 생성 및 외부 연동 시도(실패 시 재시도 대상으로 분리 기록)
 */

/**
 * [아키텍처 학습 노트 - 인프라 예외 격리] 기존의 코드에서 리팩토링
 * - application 계층은 외부 기술(Spring Data Redis 등)의 구체 예외 클래스에 직접 의존하지 않습니다.
 * - 특정 인프라 예외(RedisConnectionFailureException)를 직접 import하지 않고
 *   표준 RuntimeException 단위로 장애를 격리함으로써, 캐시 구현체가 변경되더라도
 *   핵심 유스케이스(IssueCouponService) 코드를 수정하지 않도록 보호합니다.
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

    // 구체적인 Repository나 RedisTemplate이 아닌 추상화된 아웃바운드 포트에만 의존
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

        // 1-2. 동일 이벤트에 대해 같은 사용자가 이미 발급받은 이력이 있는지 확인 (1인 1매 정책)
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

        // 외부 인메모리 저장소(Redis 등) 기반 멱등성 선점은 REDIS_ATOMIC 전략에서만 수행한다.
        // PESSIMISTIC_LOCK 전략은 외부 캐시 없이 RDB 트랜잭션과 유니크 제약만으로 동작하도록 분리한다.
        if (STRATEGY_REDIS_ATOMIC.equalsIgnoreCase(command.strategy())) {
            tryAcquireExternalIdempotencyKey(command.idempotencyKey());
        }

        // 2. 동시성 제어 전략에 따라 쿠폰 이벤트 조회 및 잔여 수량 차감
        CouponEvent event;
        int remainingAfterIssue;

        if (STRATEGY_REDIS_ATOMIC.equalsIgnoreCase(command.strategy())) {
            // [전략 A: REDIS_ATOMIC] 외부 인메모리 저장소(Redis)의 원자적 차감으로 선착순 경합 제어
            event = couponEventPort.findById(command.couponEventId())
                    .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 쿠폰 이벤트입니다: " + command.couponEventId()));

            if (!event.isIssuableAt(now)) {
                throw new IllegalStateException("현재 발급 가능한 쿠폰 이벤트 상태가 아닙니다: " + event.getStatus());
            }

            int decrementedRemaining = couponStockPort.tryDecrementStock(command.couponEventId(), 1)
                    .orElseThrow(() -> new IllegalStateException("쿠폰 재고가 소진되었거나 재고 캐시가 초기화되지 않았습니다."));

            try {
                event.decreaseRemainingQuantity(1, now);
                couponEventPort.save(event);
            } catch (RuntimeException ex) {
                // DB 반영 중 예외가 발생하면 먼저 차감한 외부 저장소 재고를 보상 트랜잭션으로 복구
                couponStockPort.restoreStock(command.couponEventId(), 1);
                throw ex;
            }
            remainingAfterIssue = decrementedRemaining;

        } else if (STRATEGY_PESSIMISTIC_LOCK.equalsIgnoreCase(command.strategy())) {
            // [전략 B: PESSIMISTIC_LOCK] RDB 행 배타 잠금(SELECT ... FOR UPDATE)으로 동시성 제어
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

        // 4. 후속 정산 작업(SettlementTask) 생성 및 외부 전송 시도 (Transactional Outbox 패턴 응용)
        // 발급과 정산 작업 적재를 단일 DB 트랜잭션으로 묶어 유실을 막고,
        // 외부 API 전송 실패 시에도 발급 자체는 롤백하지 않고 재시도 대상으로 격리한다.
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

    /**
     * 외부 재고/캐시 포트를 통한 보조 멱등성 키 선점.
     * 특정 인프라 예외(RedisConnectionFailureException 등)에 직접 의존하지 않도록
     * RuntimeException 단위로 장애를 격리하여, 이후 RDB 유니크 제약조건 검증으로 자연스럽게 이어지게 합니다.
     */
    private void tryAcquireExternalIdempotencyKey(String idempotencyKey) {
        try {
            couponStockPort.tryAcquireIdempotencyKey(idempotencyKey, "IN_PROGRESS", IDEMPOTENCY_TTL);
        } catch (RuntimeException ex) {
            log.warn("외부 캐시 멱등성 키 등록 생략 (RDB 무결성 제약으로 폴백) - idempotencyKey={}, reason={}",
                    idempotencyKey, ex.getMessage());
        }
    }
}