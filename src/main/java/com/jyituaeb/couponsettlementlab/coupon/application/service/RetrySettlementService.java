package com.jyituaeb.couponsettlementlab.coupon.application.service;

import com.jyituaeb.couponsettlementlab.coupon.application.port.in.RetrySettlementUseCase;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementClientPort;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementTaskPort;
import com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask;
import com.jyituaeb.couponsettlementlab.coupon.domain.TaskStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * [애플리케이션 서비스 - 후속 정산/알림 작업 재처리 서비스]
 * 목적: RetrySettlementUseCase를 구현해 재시도 시점이 된 작업(배치) 또는 단건 작업 재전송
 * 역할: 스케줄러(SettlementRetryScheduler)와 관리자 수동 재시도 API 양쪽에서 재사용되며
 *       최대 재시도 횟수 초과 시 DEAD_LETTER 상태로 전환해 격리
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetrySettlementService implements RetrySettlementUseCase {

    private static final int BATCH_LIMIT = 50;
    private static final int MAX_RETRY_COUNT = 3;

    private final SettlementTaskPort settlementTaskPort;
    private final SettlementClientPort settlementClientPort;

    @Override
    @Transactional
    public int retryDueTasks(LocalDateTime now) {
        List<TaskStatus> retryableStatuses = List.of(TaskStatus.PENDING, TaskStatus.FAILED);
        List<SettlementTask> dueTasks = settlementTaskPort.findDueTasks(retryableStatuses, now, BATCH_LIMIT);

        int succeeded = 0;
        for (SettlementTask task : dueTasks) {
            if (executeSingleTask(task, LocalDateTime.now())) {
                succeeded++;
            }
        }
        return succeeded;
    }

    @Override
    @Transactional
    public void retryTask(Long taskId, LocalDateTime now) {
        SettlementTask task = settlementTaskPort.findById(taskId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 정산 작업입니다: " + taskId));
        executeSingleTask(task, now);
    }

    private boolean executeSingleTask(SettlementTask task, LocalDateTime now) {
        task.markProcessing(now);
        settlementTaskPort.save(task);

        try {
            settlementClientPort.dispatch(task);
            task.markCompleted(LocalDateTime.now());
            settlementTaskPort.save(task);
            return true;
        } catch (Exception ex) {
            log.warn("정산 작업 재시도 실패 - taskId={}, retryCount={}, reason={}",
                    task.getId(), task.getRetryCount(), ex.getMessage());
            LocalDateTime executedAt = LocalDateTime.now();
            task.recordFailure(
                    ex.getMessage(),
                    executedAt.plusSeconds(15),
                    MAX_RETRY_COUNT,
                    executedAt
            );
            settlementTaskPort.save(task);
            return false;
        }
    }
}