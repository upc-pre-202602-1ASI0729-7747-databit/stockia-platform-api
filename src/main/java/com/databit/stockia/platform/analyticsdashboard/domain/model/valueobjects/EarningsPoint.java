package com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Earnings of one day of the period.
 */
public record EarningsPoint(LocalDate date, BigDecimal revenue, BigDecimal cost, BigDecimal profit) {
}
