package com.jyituaeb.couponsettlementlab.coupon.adapter.in.web;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.SettlementTaskView;
import com.jyituaeb.couponsettlementlab.coupon.domain.TaskStatus;
import java.time.LocalDateTime;

public record SettlementTaskResponse(
        Long id,
        Long couponIssueId,
        Long userId,
        String taskType,
        TaskStatus status,
        int retryCount,
        LocalDateTime nextRetryAt,
        String lastError,
        LocalDateTime updatedAt
) {
    public static SettlementTaskResponse from(SettlementTaskView view) {
        com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask task = view.task();
        return new SettlementTaskResponse(
                task.getId(),
                task.getCouponIssueId(),
                view.userId(),
                task.getTaskType(),
                task.getStatus(),
                task.getRetryCount(),
                task.getNextRetryAt(),
                task.getLastError(),
                task.getUpdatedAt()
        );
    }
}
