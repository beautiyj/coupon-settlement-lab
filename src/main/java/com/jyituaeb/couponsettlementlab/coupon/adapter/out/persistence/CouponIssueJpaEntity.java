package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.domain.CouponIssue;
import com.jyituaeb.couponsettlementlab.coupon.domain.IssueStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * [JPA 엔티티 - 쿠폰 발급 내역(coupon_issues 매핑 JPA 엔티티)]
 * 목적: MySQL의 coupon_issues 테이블과 매핑하기 위한 영속성 전용 모델.
 * 역할: 순수 도메인 모델(CouponIssue)과 1:1로 대응하며, 멱등성 키·전략·상태 이력을
 *       DB에 저장하고 조회할 때 도메인 모델로 변환합니다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "coupon_issues")
public class CouponIssueJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "coupon_event_id", nullable = false)
    private Long couponEventId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(nullable = false, length = 30)
    private String strategy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IssueStatus status;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    // 도메인 모델(CouponIssue) -> DB 저장용 JPA 엔티티 변환
    public static CouponIssueJpaEntity fromDomain(CouponIssue domain) {
        CouponIssueJpaEntity entity = new CouponIssueJpaEntity();
        entity.id = domain.getId();
        entity.couponEventId = domain.getCouponEventId();
        entity.userId = domain.getUserId();
        entity.idempotencyKey = domain.getIdempotencyKey();
        entity.strategy = domain.getStrategy();
        entity.status = domain.getStatus();
        entity.issuedAt = domain.getIssuedAt();
        return entity;
    }

    // JPA 엔티티 -> 순수 도메인 모델(CouponIssue) 변환
    public CouponIssue toDomain() {
        return new CouponIssue(
                id,
                couponEventId,
                userId,
                idempotencyKey,
                strategy,
                status,
                issuedAt
        );
    }
}