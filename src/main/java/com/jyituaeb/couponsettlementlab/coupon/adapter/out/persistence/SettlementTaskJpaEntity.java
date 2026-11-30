package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask;
import com.jyituaeb.couponsettlementlab.coupon.domain.TaskStatus;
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
 * [JPA 엔티티 - 후속 정산/알림 작업(settlement_tasks 매핑 JPA 엔티티)]
 * 목적: MySQL의 settlement_tasks 테이블과 매핑하기 위한 영속성 전용 모델.
 * 역할: 순수 도메인 모델(SettlementTask)과 1:1로 대응하며, 재시도 횟수·다음 재시도 시각·
 *       마지막 실패 사유를 DB에 저장/조회할 때 도메인 모델로 변환합니다.
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "settlement_tasks")
public class SettlementTaskJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "coupon_issue_id", nullable = false)
    private Long couponIssueId;

    @Column(name = "task_type", nullable = false, length = 30)
    private String taskType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    @Column(name = "next_retry_at")
    private LocalDateTime nextRetryAt;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // 도메인 모델(SettlementTask) -> DB 저장용 JPA 엔티티 변환
    public static SettlementTaskJpaEntity fromDomain(SettlementTask domain) {
        SettlementTaskJpaEntity entity = new SettlementTaskJpaEntity();
        entity.id = domain.getId();
        entity.couponIssueId = domain.getCouponIssueId();
        entity.taskType = domain.getTaskType();
        entity.status = domain.getStatus();
        entity.retryCount = domain.getRetryCount();
        entity.nextRetryAt = domain.getNextRetryAt();
        entity.lastError = domain.getLastError();
        entity.createdAt = domain.getCreatedAt();
        entity.updatedAt = domain.getUpdatedAt();
        return entity;
    }

    // JPA 엔티티 -> 순수 도메인 모델(SettlementTask) 변환
    public SettlementTask toDomain() {
        return new SettlementTask(
                id,
                couponIssueId,
                taskType,
                status,
                retryCount,
                nextRetryAt,
                lastError,
                createdAt,
                updatedAt
        );
    }
}