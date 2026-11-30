package com.databit.stockia.platform.analyticsdashboard.interfaces.rest.resources;

import java.math.BigDecimal;

/**
 * date as yyyy-MM-dd; amounts in soles.
 */
public record EarningsPointResource(String date, BigDecimal revenue, BigDecimal cost, BigDecimal profit) {
}
