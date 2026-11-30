package com.databit.stockia.platform.analyticsdashboard.interfaces.rest.resources;

import java.math.BigDecimal;

public record EarningsLineResource(String dishName, int portions, BigDecimal revenue, BigDecimal cost, BigDecimal profit) {
}
