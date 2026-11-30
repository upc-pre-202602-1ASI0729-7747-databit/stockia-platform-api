package com.databit.stockia.platform.mlrecommendations.interfaces.rest.resources;

/**
 * period: DAY (today), WEEK (7 days) or MONTH (30 days). Without period, horizonDays (1 to 31) is used,
 * and 7 days when both are missing.
 */
public record GenerateDemandForecastResource(Integer horizonDays, String period) {
}
