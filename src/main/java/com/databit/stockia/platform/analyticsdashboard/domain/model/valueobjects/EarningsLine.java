package com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects;

import java.math.BigDecimal;

/**
 * Earnings of one dish in the period.
 */
public record EarningsLine(String dishName, int portions, BigDecimal revenue, BigDecimal cost, BigDecimal profit) {
}
