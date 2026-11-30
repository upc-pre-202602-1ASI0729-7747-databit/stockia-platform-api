package com.databit.stockia.platform.analyticsdashboard.domain;

import com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects.DishSale;
import com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects.EarningsPeriod;
import com.databit.stockia.platform.analyticsdashboard.domain.services.EarningsCalculator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EarningsCalculatorTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 29);

    private static DishSale sale(LocalDate date, String dish, int portions, String cost, String salePrice) {
        return new DishSale(date, dish, portions, new BigDecimal(cost), salePrice == null ? null : new BigDecimal(salePrice));
    }

    @Test
    void theWeekIsTheLastSevenDaysComparedWithTheSevenBefore() {
        var sales = List.of(
                sale(TODAY, "Lomo Saltado", 10, "120", "38"),
                sale(TODAY.minusDays(6), "Ceviche", 5, "50", "30"),
                sale(TODAY.minusDays(7), "Lomo Saltado", 4, "48", "38"),
                sale(TODAY.minusDays(20), "Lomo Saltado", 100, "1200", "38"));

        var earnings = EarningsCalculator.calculate(EarningsPeriod.WEEK, TODAY, sales);

        assertThat(earnings.from()).isEqualTo(TODAY.minusDays(6));
        assertThat(earnings.to()).isEqualTo(TODAY);
        assertThat(earnings.revenue()).isEqualByComparingTo("530");
        assertThat(earnings.cost()).isEqualByComparingTo("170");
        assertThat(earnings.profit()).isEqualByComparingTo("360");
        assertThat(earnings.marginPercent()).isEqualByComparingTo("67.9");
        assertThat(earnings.previousProfit()).isEqualByComparingTo("104");
        assertThat(earnings.profitChangePercent()).isEqualByComparingTo("246.2");
        assertThat(earnings.portionsSold()).isEqualTo(15);
        assertThat(earnings.estimatedPrices()).isFalse();
        assertThat(earnings.series()).hasSize(7);
        assertThat(earnings.series().getLast().profit()).isEqualByComparingTo("260");
        assertThat(earnings.topDishes()).extracting(line -> line.dishName()).containsExactly("Lomo Saltado", "Ceviche");
    }

    @Test
    void aDishWithoutMenuPriceIsValuedWithTheTargetFoodCost() {
        var earnings = EarningsCalculator.calculate(EarningsPeriod.DAY, TODAY, List.of(sale(TODAY, "Pizza", 2, "7", null)));

        assertThat(earnings.revenue()).isEqualByComparingTo("20");
        assertThat(earnings.profit()).isEqualByComparingTo("13");
        assertThat(earnings.estimatedPrices()).isTrue();
        assertThat(earnings.profitChangePercent()).isNull();
        assertThat(earnings.series()).hasSize(1);
    }

    @Test
    void theMonthHasThirtyDaysAndNoSalesMeansZero() {
        var earnings = EarningsCalculator.calculate(EarningsPeriod.MONTH, TODAY, List.of());

        assertThat(earnings.series()).hasSize(30);
        assertThat(earnings.from()).isEqualTo(TODAY.minusDays(29));
        assertThat(earnings.revenue()).isEqualByComparingTo("0");
        assertThat(earnings.marginPercent()).isEqualByComparingTo("0");
        assertThat(earnings.topDishes()).isEmpty();
    }
}
