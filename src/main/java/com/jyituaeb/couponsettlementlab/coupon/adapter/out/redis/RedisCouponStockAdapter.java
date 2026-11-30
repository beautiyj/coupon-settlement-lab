package com.jyituaeb.couponsettlementlab.coupon.adapter.out.redis;

import com.jyituaeb.couponsettlementlab.coupon.application.port.out.CouponStockPort;
import java.time.Duration;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * [아웃바운드 Redis 어댑터: Redis 재고 차감·멱등성 어댑터 (CouponStockPort 구현체)]
 * 목적: application/port/out의 CouponStockPort를 Redis(StringRedisTemplate)로 구현
 * 역할: 원자적 재고 차감/복구 및 요청 멱등성 키 TTL 선점/조회 담당
 */
@Component
@RequiredArgsConstructor
public class RedisCouponStockAdapter implements CouponStockPort {

    private static final String STOCK_KEY_PREFIX = "coupon:stock:event:";
    private static final String IDEMPOTENCY_KEY_PREFIX = "coupon:idempotency:";

    private final StringRedisTemplate stringRedisTemplate;

    // 이벤트 시작 시 DB 잔여 수량을 Redis 초기 재고 키로 세팅할 때 활용
    public void initializeStockIfAbsent(Long couponEventId, int remainingQuantity) {
        String key = stockKey(couponEventId);
        stringRedisTemplate.opsForValue().setIfAbsent(key, String.valueOf(remainingQuantity));
    }

    @Override
    public Optional<Integer> tryDecrementStock(Long couponEventId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        String key = stockKey(couponEventId);
        Long decremented = stringRedisTemplate.opsForValue().decrement(key, quantity);
        if (decremented == null) {
            return Optional.empty();
        }
        // 차감 결과가 음수면 재고 부족이므로 즉시 원복 후 empty 반환
        if (decremented < 0) {
            stringRedisTemplate.opsForValue().increment(key, quantity);
            return Optional.empty();
        }
        return Optional.of(decremented.intValue());
    }

    @Override
    public void restoreStock(Long couponEventId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        stringRedisTemplate.opsForValue().increment(stockKey(couponEventId), quantity);
    }

    @Override
    public boolean tryAcquireIdempotencyKey(String idempotencyKey, String value, Duration ttl) {
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(idempotencyKey(idempotencyKey), value, ttl);
        return Boolean.TRUE.equals(acquired);
    }

    @Override
    public Optional<String> getIdempotencyValue(String idempotencyKey) {
        return Optional.ofNullable(
                stringRedisTemplate.opsForValue().get(idempotencyKey(idempotencyKey))
        );
    }

    private String stockKey(Long couponEventId) {
        return STOCK_KEY_PREFIX + couponEventId;
    }

    private String idempotencyKey(String key) {
        return IDEMPOTENCY_KEY_PREFIX + key;
    }
}