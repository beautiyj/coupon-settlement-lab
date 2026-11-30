package com.jyituaeb.couponsettlementlab.global.config;

import com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence.CouponEventJpaEntity;
import com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence.JpaCouponEventRepository;
import com.jyituaeb.couponsettlementlab.coupon.adapter.out.redis.RedisCouponStockAdapter;
import com.jyituaeb.couponsettlementlab.coupon.domain.CouponEvent;
import com.jyituaeb.couponsettlementlab.coupon.domain.EventStatus;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * [로컬 초기 데이터 및 Redis 재고 적재 설정]
 * 목적:
 *  1) 테스트용 쿠폰 이벤트가 비어 있을 때 기본 이벤트(1번) 생성
 *  2) REDIS_ATOMIC 전략 검증을 위해 DB 잔여 수량을 Redis 재고 키에 반영
 */

// 서버 시작 시 1번 테스트 쿠폰 이벤트가 없으면 생성하고
// DB 잔여 수량을 Redis 재고 키(coupon:stock:event:{id})에 동기화
@Slf4j
@Configuration
@RequiredArgsConstructor
public class LocalDataInitializer {

    private final JpaCouponEventRepository jpaCouponEventRepository;
    private final RedisCouponStockAdapter redisCouponStockAdapter;

    @Bean
    public ApplicationRunner initCouponEventAndRedisStock() {
        return args -> {
            LocalDateTime now = LocalDateTime.now();

            CouponEvent event = jpaCouponEventRepository.findById(1L)
                    .map(CouponEventJpaEntity::toDomain)
                    .orElseGet(() -> {
                        CouponEvent created = new CouponEvent(
                                null,
                                "선착순 100명 특별 쿠폰 이벤트",
                                EventStatus.OPEN,
                                100,
                                100,
                                now.minusHours(1),
                                now.plusDays(7),
                                now,
                                now
                        );
                        return jpaCouponEventRepository.save(CouponEventJpaEntity.fromDomain(created))
                                .toDomain();
                    });

            redisCouponStockAdapter.initializeStockIfAbsent(event.getId(), event.getRemainingQuantity());

            log.info("초기 쿠폰 이벤트 & Redis 재고 준비 완료 - eventId={}, title={}, status={}, remaining={}",
                    event.getId(), event.getTitle(), event.getStatus(), event.getRemainingQuantity());
        };
    }
}