package com.databit.stockia.platform.analyticsdashboard.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.List;

/**
 * GET /dashboard/earnings?period=DAY|WEEK|MONTH. Amounts in soles; percentages with one decimal.
 */
public record EarningsResource(String period, String from, String to, BigDecimal revenue, BigDecimal cost, BigDecimal profit,
                               BigDecimal marginPercent, BigDecimal previousRevenue, BigDecimal previousProfit, BigDecimal profitChangePercent,
                               int portionsSold, boolean estimatedPrices, List<EarningsPointResource> series, List<EarningsLineResource> topDishes) {
}
