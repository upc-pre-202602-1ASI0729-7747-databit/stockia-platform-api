package com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects;

import java.time.LocalDate;
import java.util.List;

/**
 * Weather of today in the restaurant, the usual weather of the month and what to prepare.
 */
public record TodayWeatherRecommendations(LocalDate date, String condition, double tempMaxC, double usualTempMaxC, double precipitationMm,
                                          String weatherSource, ForecastMethod method, List<WeatherRecommendation> items) {
    public TodayWeatherRecommendations {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
