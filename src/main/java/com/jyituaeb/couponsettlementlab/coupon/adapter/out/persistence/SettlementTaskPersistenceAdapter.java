package com.jyituaeb.couponsettlementlab.coupon.adapter.out.persistence;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.SettlementTaskView;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementTaskPort;
import com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask;
import com.jyituaeb.couponsettlementlab.coupon.domain.TaskStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

/**
 * [아웃바운드 영속성 어댑터 - 후속 정산/알림 작업(SettlementTaskPort 구현체)]
 * 목적: application/port/out의 SettlementTaskPort를 JPA 리포지토리로 구현
 */
@Repository
@RequiredArgsConstructor
public class SettlementTaskPersistenceAdapter implements SettlementTaskPort {

    private final JpaSettlementTaskRepository jpaSettlementTaskRepository;

    @Override
    public Optional<SettlementTask> findById(Long taskId) {
        return jpaSettlementTaskRepository.findById(taskId)
                .map(SettlementTaskJpaEntity::toDomain);
    }

    @Override
    public SettlementTask save(SettlementTask task) {
        SettlementTaskJpaEntity saved = jpaSettlementTaskRepository.save(
                SettlementTaskJpaEntity.fromDomain(task)
        );
        return saved.toDomain();
    }

    @Override
    public List<SettlementTask> findDueTasks(List<TaskStatus> statuses, LocalDateTime now, int limit) {
        return jpaSettlementTaskRepository.findDueTasks(statuses, now, PageRequest.of(0, limit))
                .stream()
                .map(SettlementTaskJpaEntity::toDomain)
                .toList();
    }

    @Override
    public long countByCouponEventIdAndStatus(Long couponEventId, TaskStatus status) {
        return jpaSettlementTaskRepository.countByCouponEventIdAndStatus(couponEventId, status);
    }

    @Override
    public List<SettlementTaskView> findByCouponEventId(Long couponEventId) {
        return jpaSettlementTaskRepository.findByCouponEventId(couponEventId)
                .stream()
                .map(row -> new SettlementTaskView(
                        ((SettlementTaskJpaEntity) row[0]).toDomain(),
                        (Long) row[1]
                ))
                .toList();
    }
}