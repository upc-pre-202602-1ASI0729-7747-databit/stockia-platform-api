package com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Earnings of the restaurant in a period (amounts in soles): sales at menu price, cost of the
 * ingredients sold and gross profit, compared with the previous period of the same length.
 *
 * @param marginPercent       profit / revenue, in percent
 * @param profitChangePercent profit against the previous period, in percent (null when it was 0)
 * @param estimatedPrices     true when a dish without menu price was valued with the target food cost
 * @param series              one point per day of the period
 * @param topDishes           the dishes with the most profit
 */
public record Earnings(EarningsPeriod period, LocalDate from, LocalDate to, BigDecimal revenue, BigDecimal cost, BigDecimal profit,
                       BigDecimal marginPercent, BigDecimal previousRevenue, BigDecimal previousProfit, BigDecimal profitChangePercent,
                       int portionsSold, boolean estimatedPrices, List<EarningsPoint> series, List<EarningsLine> topDishes) {
    public Earnings {
        series = List.copyOf(series);
        topDishes = List.copyOf(topDishes);
    }
}
