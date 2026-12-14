package com.jyituaeb.couponsettlementlab.coupon.adapter.in.web;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.AdminSummaryResult;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.GetAdminSummaryUseCase;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.GetSettlementTasksUseCase;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.RetrySettlementUseCase;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * [인바운드 웹 어댑터 - 관리자 운영/모니터링 API(관리자 요약 조회 및 정산 재시도 REST 컨트롤러)]
 * 목적: /admin 화면에서 이벤트 요약 지표 조회 및 후속 정산 작업 수동 재시도 실행
 * 역할: GetAdminSummaryUseCase, RetrySettlementUseCase(port/in)만 호출하여 계층 경계 유지
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminCouponController {

    private final GetAdminSummaryUseCase getAdminSummaryUseCase;
    private final GetSettlementTasksUseCase getSettlementTasksUseCase;
    private final RetrySettlementUseCase retrySettlementUseCase;

    @GetMapping("/events/{couponEventId}/summary")
    public ResponseEntity<AdminSummaryResponse> getSummary(@PathVariable Long couponEventId) {
        AdminSummaryResult summary = getAdminSummaryUseCase.getSummary(couponEventId);
        return ResponseEntity.ok(AdminSummaryResponse.from(summary));
    }

    @GetMapping("/events/{couponEventId}/settlement-tasks")
    public ResponseEntity<List<SettlementTaskResponse>> getTasks(@PathVariable Long couponEventId) {
        List<SettlementTaskResponse> tasks = getSettlementTasksUseCase.getTasks(couponEventId)
                .stream()
                .map(SettlementTaskResponse::from)
                .toList();
        return ResponseEntity.ok(tasks);
    }

    @PostMapping("/settlement-tasks/{taskId}/retry")
    public ResponseEntity<?> retryTask(@PathVariable Long taskId) {
        retrySettlementUseCase.retryTask(taskId, LocalDateTime.now());
        return ResponseEntity.ok(Map.of(
                "taskId", taskId,
                "status", "RETRIED"
        ));
    }

    @PostMapping("/settlement-tasks/retry-due")
    public ResponseEntity<?> retryDueTasks() {
        int processedCount = retrySettlementUseCase.retryDueTasks(LocalDateTime.now());
        return ResponseEntity.ok(Map.of(
                "processedCount", processedCount
        ));
    }
}