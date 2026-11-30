package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.domain.CouponEvent;
import com.jyituaeb.couponsettlementlab.coupon.domain.EventStatus;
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
 * [JPA 엔티티 - 쿠폰 이벤트(coupon_events 매핑 JPA 엔티티)]
 * 목적: MySQL의 coupon_events 테이블과 매핑하기 위한 영속성 전용 모델
 * 역할: 순수 도메인 모델(CouponEvent)과 1:1로 대응하며, fromDomain() / toDomain()으로
 *       도메인 계층과 JPA/DB 기술 계층의 경계 분리
 */

// 순수 도메인 모델(domain)과 DB 테이블 매핑용 JPA 엔티티(*JpaEntity)를 1:1로 분리하는 클린 아키텍처
// 영속성: 프로그램이 꺼지거나 요청이 끝나도 데이터가 사라지지 않고 DB 등에 오래 유지·보존되는 성질
// Spring Data JPA(JPA / Hibernate)를 이용해 MySQL 테이블에 데이터를 저장·조회·잠금 처리하는 기술 목적의 폴더
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "coupon_events")
public class CouponEventJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status;

    @Column(name = "total_quantity", nullable = false)
    private int totalQuantity;

    @Column(name = "remaining_quantity", nullable = false)
    private int remainingQuantity;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // 도메인 모델(CouponEvent) -> DB 저장용 JPA 엔티티 변환
    public static CouponEventJpaEntity fromDomain(CouponEvent domain) {
        CouponEventJpaEntity entity = new CouponEventJpaEntity();
        entity.id = domain.getId();
        entity.title = domain.getTitle();
        entity.status = domain.getStatus();
        entity.totalQuantity = domain.getTotalQuantity();
        entity.remainingQuantity = domain.getRemainingQuantity();
        entity.startsAt = domain.getStartsAt();
        entity.endsAt = domain.getEndsAt();
        entity.createdAt = domain.getCreatedAt();
        entity.updatedAt = domain.getUpdatedAt();
        return entity;
    }

    // JPA 엔티티 -> 순수 도메인 모델(CouponEvent) 변환
    public CouponEvent toDomain() {
        return new CouponEvent(
                id,
                title,
                status,
                totalQuantity,
                remainingQuantity,
                startsAt,
                endsAt,
                createdAt,
                updatedAt
        );
    }
}