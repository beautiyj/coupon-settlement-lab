package com.jyituaeb.couponsettlementlab.coupon.adapter.in.scheduler;

import com.jyituaeb.couponsettlementlab.coupon.application.port.in.RetrySettlementUseCase;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * [인바운드 스케줄러 어댑터 (RetrySettlementUseCase 호출 진입점)]
 * 목적: 주기적으로 후속 정산/알림 재처리 유스케이스(RetrySettlementUseCase)를 실행하는 외부 트리거
 * 역할: DB 리포지토리나 JPA 엔티티를 직접 건드리지 않고, application/port/in 인터페이스만 호출
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SettlementRetryScheduler {

    private final RetrySettlementUseCase retrySettlementUseCase;

    @Scheduled(fixedDelay = 60000)
    public void retry() {
        int processedCount = retrySettlementUseCase.retryDueTasks(LocalDateTime.now());
        if (processedCount > 0) {
            log.info("정산 재시도 스케줄러 처리 완료 - processedCount={}", processedCount);
        }
    }
}