package com.jyituaeb.couponsettlementlab.coupon.application.service;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.SettlementTaskView;
import com.jyituaeb.couponsettlementlab.coupon.application.port.in.GetSettlementTasksUseCase;
import com.jyituaeb.couponsettlementlab.coupon.application.port.out.SettlementTaskPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetSettlementTasksService implements GetSettlementTasksUseCase {

    private final SettlementTaskPort settlementTaskPort;

    @Override
    public List<SettlementTaskView> getTasks(Long couponEventId) {
        return settlementTaskPort.findByCouponEventId(couponEventId);
    }
}
