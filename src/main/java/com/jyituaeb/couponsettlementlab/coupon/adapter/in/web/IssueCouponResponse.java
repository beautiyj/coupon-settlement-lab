package com.jyituaeb.couponsettlementlab.coupon.adapter.in.web;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.IssueCouponResult;
import com.jyituaeb.couponsettlementlab.coupon.domain.IssueStatus;
import java.time.LocalDateTime;
import lombok.Builder;

/**
 * [웹 인바운드 응답 DTO(쿠폰 발급 HTTP 응답 DTO)]
 * 목적: 유스케이스 처리 결과(IssueCouponResult)를 HTTP JSON 응답 형식으로 변환해 반환
 */
@Builder
public record IssueCouponResponse(
        Long issueId,
        Long couponEventId,
        Long userId,
        String idempotencyKey,
        String strategy,
        IssueStatus status,
        int remainingQuantity,
        boolean duplicated,
        LocalDateTime issuedAt
) {
    public static IssueCouponResponse from(IssueCouponResult result) {
        return IssueCouponResponse.builder()
                .issueId(result.issueId())
                .couponEventId(result.couponEventId())
                .userId(result.userId())
                .idempotencyKey(result.idempotencyKey())
                .strategy(result.strategy())
                .status(result.status())
                .remainingQuantity(result.remainingQuantity())
                .duplicated(result.duplicated())
                .issuedAt(result.issuedAt())
                .build();
    }
}