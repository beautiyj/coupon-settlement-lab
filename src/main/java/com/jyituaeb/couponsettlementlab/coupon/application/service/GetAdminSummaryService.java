package com.jyituaeb.couponsettlementlab.coupon.application.service;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.AdminSummaryResult;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.GetAdminSummaryUseCase;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponEventPort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponIssuePort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementTaskPort;
import com.jyituaeb.couponsettlementlab.coupon.domain.CouponEvent;
import com.jyituaeb.couponsettlementlab.coupon.domain.IssueStatus;
import com.jyituaeb.couponsettlementlab.coupon.domain.TaskStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * [애플리케이션 서비스 - 관리자 운영 요약 조회 서비스]
 * 목적: GetAdminSummaryUseCase를 구현해 운영 모니터링(/admin)에 필요한 핵심 지표 집계
 * 역할: 쿠폰 이벤트 잔여 수량·상태, 누적 발급 수, 후속 정산 작업 상태별 건수를 조회해
 *       AdminSummaryResult DTO로 조립하여 반환
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetAdminSummaryService implements GetAdminSummaryUseCase {

    private final CouponEventPort couponEventPort;
    private final CouponIssuePort couponIssuePort;
    private final SettlementTaskPort settlementTaskPort;

    @Override
    public AdminSummaryResult getSummary(Long couponEventId) {
        CouponEvent event = couponEventPort.findById(couponEventId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 쿠폰 이벤트입니다: " + couponEventId));

        long issuedCount = couponIssuePort.countByCouponEventIdAndStatus(couponEventId, IssueStatus.ISSUED);

        long pendingCount = settlementTaskPort.countByCouponEventIdAndStatus(couponEventId, TaskStatus.PENDING);
        long processingCount = settlementTaskPort.countByCouponEventIdAndStatus(couponEventId, TaskStatus.PROCESSING);
        long completedCount = settlementTaskPort.countByCouponEventIdAndStatus(couponEventId, TaskStatus.COMPLETED);
        long failedCount = settlementTaskPort.countByCouponEventIdAndStatus(couponEventId, TaskStatus.FAILED);
        long deadLetterCount = settlementTaskPort.countByCouponEventIdAndStatus(couponEventId, TaskStatus.DEAD_LETTER);

        return AdminSummaryResult.builder()
                .couponEventId(event.getId())
                .eventTitle(event.getTitle())
                .eventStatus(event.getStatus())
                .totalQuantity(event.getTotalQuantity())
                .remainingQuantity(event.getRemainingQuantity())
                .startsAt(event.getStartsAt())
                .endsAt(event.getEndsAt())
                .issuedCount(issuedCount)
                .pendingTaskCount(pendingCount + processingCount)
                .completedTaskCount(completedCount)
                .failedTaskCount(failedCount)
                .deadLetterTaskCount(deadLetterCount)
                .build();
    }
}