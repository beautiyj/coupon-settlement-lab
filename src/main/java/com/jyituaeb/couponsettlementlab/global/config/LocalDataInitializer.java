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

@Slf4j
@Configuration
@org.springframework.context.annotation.Profile("!test")
@RequiredArgsConstructor
public class LocalDataInitializer {

    private final JpaCouponEventRepository couponEventRepository;
    private final RedisCouponStockAdapter redisCouponStockAdapter;

    @Bean
    public ApplicationRunner initCouponEventAndRedisStock() {
        return args -> {
            LocalDateTime now = LocalDateTime.now();
            CouponEventJpaEntity eventEntity = couponEventRepository.findById(1L)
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
                        return couponEventRepository.save(CouponEventJpaEntity.fromDomain(created));
                    });

            try {
                redisCouponStockAdapter.initializeStockIfAbsent(eventEntity.getId(), eventEntity.getRemainingQuantity());
                log.info("초기 쿠폰 이벤트 & Redis 재고 준비 완료 - eventId={}, title={}, status={}, remaining={}",
                        eventEntity.getId(), eventEntity.getTitle(), eventEntity.getStatus(), eventEntity.getRemainingQuantity());
            } catch (Exception e) {
                log.warn("Redis 미연결로 초기 재고 동기화 생략 (DB/PESSIMISTIC_LOCK 테스트 가능): {}", e.getMessage());
            }
        };
    }
}