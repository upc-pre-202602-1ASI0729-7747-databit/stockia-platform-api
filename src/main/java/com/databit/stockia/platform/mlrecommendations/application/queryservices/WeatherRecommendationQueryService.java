package com.databit.stockia.platform.mlrecommendations.application.queryservices;

import com.databit.stockia.platform.shared.application.result.CommandFailure;
import com.databit.stockia.platform.shared.application.result.Result;
import com.databit.stockia.platform.mlrecommendations.application.queries.GetTodayWeatherRecommendationsQuery;
import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.TodayWeatherRecommendations;

public interface WeatherRecommendationQueryService {
    /**
     * Fails with PLAN_UPGRADE_REQUIRED on the free plan and NO_DISHES without recipes.
     */
    Result<TodayWeatherRecommendations, CommandFailure> handle(GetTodayWeatherRecommendationsQuery query);
}
