package com.databit.stockia.platform.mlrecommendations.interfaces.rest.resources;

import java.util.List;

/**
 * One dish: action (PREPARE_MORE, PREPARE_LESS, KEEP), profile (WARM, COOL, NEUTRAL) and the code of
 * the reason, translated by the web application.
 */
public record WeatherRecommendationResource(String dishName, String profile, String action, int expectedUnits,
                                            int usualUnits, int changePercent, String reason, List<String> suppliesToCheck) {
}
