package com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects;

import java.util.List;

/**
 * Recommendation of the day for one dish.
 *
 * @param expectedUnits   portions expected today with today's weather
 * @param usualUnits      portions expected with the usual weather of the month
 * @param changePercent   expectedUnits against usualUnits, in percent
 * @param reason          code of the explanation (translated by the web application)
 * @param suppliesToCheck supplies without enough usable stock for expectedUnits
 */
public record WeatherRecommendation(String dishName, ThermalProfile profile, WeatherAction action, int expectedUnits, int usualUnits,
                                    int changePercent, String reason, List<String> suppliesToCheck) {
    public WeatherRecommendation {
        suppliesToCheck = suppliesToCheck == null ? List.of() : List.copyOf(suppliesToCheck);
    }
}
