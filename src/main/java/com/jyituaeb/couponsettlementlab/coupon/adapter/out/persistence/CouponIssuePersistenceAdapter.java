package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponIssuePort;
import com.jyituaeb.couponsettlementlab.coupon.domain.CouponIssue;
import com.jyituaeb.couponsettlementlab.coupon.domain.IssueStatus;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * [아웃바운드 영속성 어댑터 - 쿠폰 발급 내역(CouponIssuePort 구현체)]
 * 목적: application/port/out의 CouponIssuePort를 JPA 리포지토리로 구현
 */
@Repository
@RequiredArgsConstructor
public class CouponIssuePersistenceAdapter implements CouponIssuePort {

    private final JpaCouponIssueRepository jpaCouponIssueRepository;

    @Override
    public Optional<CouponIssue> findByIdempotencyKey(String idempotencyKey) {
        return jpaCouponIssueRepository.findByIdempotencyKey(idempotencyKey)
                .map(CouponIssueJpaEntity::toDomain);
    }

    @Override
    public Optional<CouponIssue> findByCouponEventIdAndUserId(Long couponEventId, Long userId) {
        return jpaCouponIssueRepository.findByCouponEventIdAndUserId(couponEventId, userId)
                .map(CouponIssueJpaEntity::toDomain);
    }

    @Override
    public CouponIssue save(CouponIssue couponIssue) {
        CouponIssueJpaEntity saved = jpaCouponIssueRepository.save(
                CouponIssueJpaEntity.fromDomain(couponIssue)
        );
        return saved.toDomain();
    }

    @Override
    public long countByCouponEventIdAndStatus(Long couponEventId, IssueStatus status) {
        return jpaCouponIssueRepository.countByCouponEventIdAndStatus(couponEventId, status);
    }
}