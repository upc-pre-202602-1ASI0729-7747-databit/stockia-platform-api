package com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects;

import java.util.List;

/**
 * A dish of the forecast: projected units over the horizon and units sold in the previous period of the
 * same length (the last 7 days for a weekly forecast).
 */
public record DishPlan(String dishName, int projectedUnits, int unitsSoldPreviousPeriod, List<IngredientNeed> ingredients) {
}
