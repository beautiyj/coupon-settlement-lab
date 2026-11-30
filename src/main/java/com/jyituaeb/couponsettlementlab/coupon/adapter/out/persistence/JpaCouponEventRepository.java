package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * [Spring Data JPA 리포지토리 - 쿠폰 이벤트 JPA 리포지토리]
 * 목적: CouponEventJpaEntity 기반의 DB 조회/저장 및 비관적 락(PESSIMISTIC_WRITE) 조회 제공.
 */
public interface JpaCouponEventRepository extends JpaRepository<CouponEventJpaEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM CouponEventJpaEntity e WHERE e.id = :id")
    Optional<CouponEventJpaEntity> findByIdWithPessimisticLock(@Param("id") Long id);
}