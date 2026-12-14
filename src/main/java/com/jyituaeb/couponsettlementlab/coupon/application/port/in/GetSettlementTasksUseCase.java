package com.jyituaeb.couponsettlementlab.coupon.application.port.in;

import com.jyituaeb.couponsettlementlab.coupon.application.dto.SettlementTaskView;
import java.util.List;

public interface GetSettlementTasksUseCase {
    List<SettlementTaskView> getTasks(Long couponEventId);
}
