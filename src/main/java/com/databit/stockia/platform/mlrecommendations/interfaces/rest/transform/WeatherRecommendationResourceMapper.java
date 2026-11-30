package com.databit.stockia.platform.mlrecommendations.interfaces.rest.transform;

import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.TodayWeatherRecommendations;
import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.WeatherRecommendation;
import com.databit.stockia.platform.mlrecommendations.interfaces.rest.resources.TodayWeatherRecommendationsResource;
import com.databit.stockia.platform.mlrecommendations.interfaces.rest.resources.WeatherRecommendationResource;

public final class WeatherRecommendationResourceMapper {
    private WeatherRecommendationResourceMapper() {
    }

    public static TodayWeatherRecommendationsResource toResourceFromValue(TodayWeatherRecommendations value) {
        return new TodayWeatherRecommendationsResource(value.date().toString(), value.condition(), value.tempMaxC(), value.usualTempMaxC(),
                value.precipitationMm(), value.weatherSource(), value.method().name(),
                value.items().stream().map(WeatherRecommendationResourceMapper::toResource).toList());
    }

    private static WeatherRecommendationResource toResource(WeatherRecommendation item) {
        return new WeatherRecommendationResource(item.dishName(), item.profile().name(), item.action().name(), item.expectedUnits(),
                item.usualUnits(), item.changePercent(), item.reason(), item.suppliesToCheck());
    }
}
