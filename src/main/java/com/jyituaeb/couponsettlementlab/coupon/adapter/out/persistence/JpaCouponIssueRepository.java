package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.domain.IssueStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * [Spring Data JPA 리포지토리 - 쿠폰 발급 내역(쿠폰 발급 내역 JPA 리포지토리)]
 * 목적: 멱등성 키(idempotencyKey), 이벤트+사용자 중복 발급 조회 및 상태별 건수 집계
 */
public interface JpaCouponIssueRepository extends JpaRepository<CouponIssueJpaEntity, Long> {

    Optional<CouponIssueJpaEntity> findByIdempotencyKey(String idempotencyKey);

    Optional<CouponIssueJpaEntity> findByCouponEventIdAndUserId(Long couponEventId, Long userId);

    long countByCouponEventIdAndStatus(Long couponEventId, IssueStatus status);
}