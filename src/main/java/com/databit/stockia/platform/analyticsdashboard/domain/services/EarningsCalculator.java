package com.databit.stockia.platform.analyticsdashboard.domain.services;

import com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Earnings Calculator. For each dish sold: revenue = portions × menu price, cost = cost of the
 * ingredients when it was sold, profit = revenue - cost. A dish without menu price is valued with the
 * usual target food cost of a restaurant (ingredients = 35% of the price, so price = cost / 0.35) and
 * the result is flagged as estimated. The period ends today and is compared with the one before it.
 */
public final class EarningsCalculator {
    public static final BigDecimal TARGET_FOOD_COST_RATIO = new BigDecimal("0.35");
    public static final int TOP_DISHES = 5;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private EarningsCalculator() {
    }

    public record Range(LocalDate from, LocalDate to) {
        public boolean contains(LocalDate date) {
            return !date.isBefore(from) && !date.isAfter(to);
        }
    }

    public static Range currentRange(EarningsPeriod period, LocalDate today) {
        return new Range(today.minusDays(period.days() - 1L), today);
    }

    public static Range previousRange(EarningsPeriod period, LocalDate today) {
        var current = currentRange(period, today);
        return new Range(current.from().minusDays(period.days()), current.from().minusDays(1));
    }

    /**
     * @return revenue of the sale: menu price, or cost / TARGET_FOOD_COST_RATIO when it has none
     */
    public static BigDecimal revenueOf(DishSale sale) {
        if (sale.salePrice() != null) return sale.salePrice().multiply(BigDecimal.valueOf(sale.portions()));
        return sale.cost().divide(TARGET_FOOD_COST_RATIO, 2, RoundingMode.HALF_UP);
    }

    /**
     * @param sales confirmed sales of the current and the previous period
     */
    public static Earnings calculate(EarningsPeriod period, LocalDate today, List<DishSale> sales) {
        var current = currentRange(period, today);
        var previous = previousRange(period, today);
        var currentSales = sales.stream().filter(sale -> current.contains(sale.date())).toList();
        var previousSales = sales.stream().filter(sale -> previous.contains(sale.date())).toList();

        var series = new ArrayList<EarningsPoint>();
        for (var day = current.from(); !day.isAfter(current.to()); day = day.plusDays(1)) {
            var date = day;
            var ofDay = currentSales.stream().filter(sale -> sale.date().equals(date)).toList();
            var revenue = revenue(ofDay);
            var cost = cost(ofDay);
            series.add(new EarningsPoint(date, round(revenue), round(cost), round(revenue.subtract(cost))));
        }

        var byDish = new LinkedHashMap<String, List<DishSale>>();
        currentSales.forEach(sale -> byDish.computeIfAbsent(sale.dishName(), ignored -> new ArrayList<>()).add(sale));
        var topDishes = byDish.entrySet().stream().map(dish -> {
                    var revenue = revenue(dish.getValue());
                    var cost = cost(dish.getValue());
                    return new EarningsLine(dish.getKey(), dish.getValue().stream().mapToInt(DishSale::portions).sum(), round(revenue), round(cost),
                            round(revenue.subtract(cost)));
                }).sorted(Comparator.comparing(EarningsLine::profit).reversed().thenComparing(EarningsLine::dishName))
                .limit(TOP_DISHES).toList();

        var revenue = revenue(currentSales);
        var cost = cost(currentSales);
        var profit = revenue.subtract(cost);
        var previousRevenue = revenue(previousSales);
        var previousProfit = previousRevenue.subtract(cost(previousSales));
        var margin = revenue.signum() == 0 ? BigDecimal.ZERO : profit.multiply(HUNDRED).divide(revenue, 1, RoundingMode.HALF_UP);
        var change = previousProfit.signum() == 0 ? null
                : profit.subtract(previousProfit).multiply(HUNDRED).divide(previousProfit.abs(), 1, RoundingMode.HALF_UP);
        var estimated = currentSales.stream().anyMatch(sale -> sale.salePrice() == null);
        return new Earnings(period, current.from(), current.to(), round(revenue), round(cost), round(profit), margin, round(previousRevenue),
                round(previousProfit), change, currentSales.stream().mapToInt(DishSale::portions).sum(), estimated, series, topDishes);
    }

    private static BigDecimal revenue(List<DishSale> sales) {
        return sales.stream().map(EarningsCalculator::revenueOf).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal cost(List<DishSale> sales) {
        return sales.stream().map(DishSale::cost).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
