package com.jyituaeb.couponsettlementlab.coupon.adapter.in.web;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.IssueCouponResult;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.IssueCouponUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * [인바운드 웹 어댑터 - 쿠폰 발급 API(사용자 쿠폰 발급 REST 컨트롤러)]
 * 목적: 외부 HTTP 쿠폰 발급 요청을 받아 입력을 검증(@Valid)하고 IssueCouponUseCase를 호출
 * 역할: 구체 서비스(IssueCouponService)나 JPA/Redis를 직접 알지 않고 오직 port/in 인터페이스에만 의존
 */
@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponIssueController {

    private final IssueCouponUseCase issueCouponUseCase;

    @PostMapping("/issue")
    public ResponseEntity<IssueCouponResponse> issueCoupon(@Valid @RequestBody IssueCouponRequest request) {
        IssueCouponResult result = issueCouponUseCase.issue(request.toCommand());
        return ResponseEntity.ok(IssueCouponResponse.from(result));
    }
}