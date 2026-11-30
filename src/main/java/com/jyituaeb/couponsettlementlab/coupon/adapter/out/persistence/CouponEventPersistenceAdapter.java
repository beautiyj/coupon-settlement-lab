package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponEventPort;
import com.jyituaeb.couponsettlementlab.coupon.domain.CouponEvent;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * [아웃바운드 영속성 어댑터 - 쿠폰 이벤트(CouponEventPort 구현체)]
 * 목적: application/port/out의 CouponEventPort를 JPA 리포지토리로 구현.
 * 역할: DB와 주고받은 CouponEventJpaEntity를 CouponEvent 도메인 모델로 변환해 반환합니다.
 */
@Repository
@RequiredArgsConstructor
public class CouponEventPersistenceAdapter implements CouponEventPort {

    private final JpaCouponEventRepository jpaCouponEventRepository;

    @Override
    public Optional<CouponEvent> findById(Long couponEventId) {
        return jpaCouponEventRepository.findById(couponEventId)
                .map(CouponEventJpaEntity::toDomain);
    }

    @Override
    public Optional<CouponEvent> findByIdWithLock(Long couponEventId) {
        return jpaCouponEventRepository.findByIdWithPessimisticLock(couponEventId)
                .map(CouponEventJpaEntity::toDomain);
    }

    @Override
    public CouponEvent save(CouponEvent couponEvent) {
        CouponEventJpaEntity saved = jpaCouponEventRepository.save(
                CouponEventJpaEntity.fromDomain(couponEvent)
        );
        return saved.toDomain();
    }
}