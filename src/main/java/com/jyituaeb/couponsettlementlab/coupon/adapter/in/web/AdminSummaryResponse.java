package com.jyituaeb.couponsettlementlab.coupon.adapter.in.web;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.AdminSummaryResult;
import com.jyituaeb.couponsettlementlab.coupon.domain.EventStatus;
import java.time.LocalDateTime;
import lombok.Builder;

/**
 * [웹 인바운드 응답 DTO - 관리자 모니터링 요약(관리자 요약 HTTP 응답 DTO)]
 * 목적: AdminSummaryResult를 /admin 프론트엔드 화면에서 소비하는 JSON 응답 형태로 변환합니다.
 */
@Builder
public record AdminSummaryResponse(
        Long couponEventId,
        String eventTitle,
        EventStatus eventStatus,
        int totalQuantity,
        int remainingQuantity,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        long issuedCount,
        long pendingTaskCount,
        long completedTaskCount,
        long failedTaskCount,
        long deadLetterTaskCount
) {
    public static AdminSummaryResponse from(AdminSummaryResult result) {
        return AdminSummaryResponse.builder()
                .couponEventId(result.couponEventId())
                .eventTitle(result.eventTitle())
                .eventStatus(result.eventStatus())
                .totalQuantity(result.totalQuantity())
                .remainingQuantity(result.remainingQuantity())
                .startsAt(result.startsAt())
                .endsAt(result.endsAt())
                .issuedCount(result.issuedCount())
                .pendingTaskCount(result.pendingTaskCount())
                .completedTaskCount(result.completedTaskCount())
                .failedTaskCount(result.failedTaskCount())
                .deadLetterTaskCount(result.deadLetterTaskCount())
                .build();
    }
}