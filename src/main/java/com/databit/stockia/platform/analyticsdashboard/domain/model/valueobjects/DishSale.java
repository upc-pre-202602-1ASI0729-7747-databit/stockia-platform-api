package com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Portions of a dish sold on a day: cost of their ingredients and menu price (null when not set).
 */
public record DishSale(LocalDate date, String dishName, int portions, BigDecimal cost, BigDecimal salePrice) {
}
