package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.domain.TaskStatus;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * [Spring Data JPA 리포지토리 - 후속 정산/알림 작업용 JPA 리포지토리]
 * 목적: 재시도 시점이 도래한 태스크 조회 및 이벤트별 상태별 태스크 수 집계
 */
public interface JpaSettlementTaskRepository extends JpaRepository<SettlementTaskJpaEntity, Long> {

    @Query("""
            SELECT t FROM SettlementTaskJpaEntity t
            WHERE t.status IN :statuses
              AND (t.nextRetryAt IS NULL OR t.nextRetryAt <= :now)
            ORDER BY t.nextRetryAt ASC, t.id ASC
            """)
    List<SettlementTaskJpaEntity> findDueTasks(
            @Param("statuses") List<TaskStatus> statuses,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(t) FROM SettlementTaskJpaEntity t
            JOIN CouponIssueJpaEntity i ON t.couponIssueId = i.id
            WHERE i.couponEventId = :couponEventId
              AND t.status = :status
            """)
    long countByCouponEventIdAndStatus(
            @Param("couponEventId") Long couponEventId,
            @Param("status") TaskStatus status
    );

    @Query("""
            SELECT t, i.userId FROM SettlementTaskJpaEntity t
            JOIN CouponIssueJpaEntity i ON t.couponIssueId = i.id
            WHERE i.couponEventId = :couponEventId
            ORDER BY t.updatedAt DESC, t.id DESC
            """)
    List<Object[]> findByCouponEventId(
            @Param("couponEventId") Long couponEventId
    );
}

