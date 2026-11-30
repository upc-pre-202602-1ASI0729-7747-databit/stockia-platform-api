package com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects;

import java.util.List;

/**
 * Units of a dish the model expects today with today's weather and with the usual weather of the
 * month (same sales history and calendar), plus what one portion needs.
 */
public record DishWeatherDemand(String dishName, double unitsWithTodayWeather, double unitsWithUsualWeather, List<IngredientNeed> ingredients) {
    public DishWeatherDemand {
        ingredients = ingredients == null ? List.of() : List.copyOf(ingredients);
    }
}
