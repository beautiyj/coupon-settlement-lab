package com.jyituaeb.couponsettlementlab.coupon.adapter.in.web;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.IssueCouponCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Builder;

/**
 * [웹 인바운드 요청 DTO (폰 발급 HTTP 요청 바디 DTO)]
 * 목적: HTTP POST /api/coupons/issue 요청 JSON 바디를 검증하고 바인딩합니다.
 * 역할: 웹 API 스펙과 애플리케이션 계층의 입력(IssueCouponCommand)을 분리합니다.
 */
@Builder
public record IssueCouponRequest(
        @NotNull(message = "쿠폰 이벤트 ID는 필수입니다.")
        @Positive(message = "쿠폰 이벤트 ID는 양수여야 합니다.")
        Long couponEventId,

        @NotNull(message = "사용자 ID는 필수입니다.")
        @Positive(message = "사용자 ID는 양수여야 합니다.")
        Long userId,

        @NotBlank(message = "멱등성 키는 필수입니다.")
        @Size(max = 100, message = "멱등성 키는 100자를 초과할 수 없습니다.")
        String idempotencyKey,

        @NotBlank(message = "동시성 제어 전략은 필수입니다.")
        @Size(max = 30, message = "전략명은 30자를 초과할 수 없습니다.")
        String strategy
) {
    public IssueCouponCommand toCommand() {
        return IssueCouponCommand.builder()
                .couponEventId(couponEventId)
                .userId(userId)
                .idempotencyKey(idempotencyKey)
                .strategy(strategy)
                .build();
    }
}