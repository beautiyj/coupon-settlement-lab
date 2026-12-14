package com.jyituaeb.couponsettlementlab.coupon.application.dto;

import com.jyituaeb.couponsettlementlab.coupon.domain.SettlementTask;

public record SettlementTaskView(SettlementTask task, Long userId) {
}
