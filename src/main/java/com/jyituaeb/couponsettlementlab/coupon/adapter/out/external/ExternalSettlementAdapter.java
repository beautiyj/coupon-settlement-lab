package com.jyituaeb.couponsettlementlab.coupon.adapter.out.external;

import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementClientPort;
import com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * [아웃바운드 외부 연동 어댑터: 외부 정산/알림 연동 어댑터(SettlementClientPort 구현체)]
 * 목적: application/port/out의 SettlementClientPort를 구현해 외부 정산/알림 시스템과 통신
 * 역할: 외부 시스템 전송 경계를 분리하며, 실패 시 예외를 던져 호출 측(서비스/스케줄러)이
 *       재시도 횟수 증가 및 DEAD_LETTER 전환 기록 처리하는 용도
 */

// 외부 장소, 서버·DB 바깥에 있는 외부 시스템/외부 API/외부 연동 클라이언트와 통신하는 곳
// 현 프로젝트에선 쿠폰 발급 후 외부 정산 시스템이나 알림 서버로 데이터를 보낼 때 쓰는
// SettlementClientPort 구현체가 들어가는 자리
@Slf4j
@Component
public class ExternalSettlementAdapter implements SettlementClientPort {

    @Override
    public void dispatch(SettlementTask task) {
        log.info("후속 정산/알림 작업 전송 - taskId={}, issueId={}, taskType={}, retryCount={}",
                task.getId(), task.getCouponIssueId(), task.getTaskType(), task.getRetryCount());

        // 재시도 및 DEAD_LETTER 전이 흐름을 검증할 때 실패를 유도할 수 있는 테스트 훅
        if ("FORCE_FAIL".equalsIgnoreCase(task.getLastError())) {
            throw new IllegalStateException("외부 정산 시스템 연동 실패 (시뮬레이션)");
        }
    }
}