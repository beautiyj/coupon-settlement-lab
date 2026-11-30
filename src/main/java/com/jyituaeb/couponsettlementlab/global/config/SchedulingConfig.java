package com.jyituaeb.couponsettlementlab.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * [전역 스케줄링 설정(스케줄러 활성화)]
 * 목적: @Scheduled 기반의 인바운드 스케줄러(SettlementRetryScheduler) 활성화(실제로 주기 실행되도록)
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}