package com.databit.stockia.platform.analyticsdashboard.application.queries;

import com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects.EarningsPeriod;

public record GetEarningsQuery(Long restaurantId, EarningsPeriod period) {
}
