package com.databit.stockia.platform.mlrecommendations.interfaces.rest.resources;

import java.util.List;

/**
 * GET /weather-recommendations/today. condition: SUNNY, CLOUDY, DRIZZLE or RAIN; weatherSource:
 * open-meteo or climatology; method: MACHINE_LEARNING or BASELINE.
 */
public record TodayWeatherRecommendationsResource(String date, String condition, double tempMaxC, double usualTempMaxC, double precipitationMm,
                                                  String weatherSource, String method, List<WeatherRecommendationResource> recommendations) {
}
