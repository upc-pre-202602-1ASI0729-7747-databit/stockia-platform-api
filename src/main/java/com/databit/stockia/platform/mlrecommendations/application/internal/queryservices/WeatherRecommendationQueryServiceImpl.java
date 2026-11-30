package com.databit.stockia.platform.mlrecommendations.application.internal.queryservices;

import com.databit.stockia.platform.shared.application.result.CommandFailure;
import com.databit.stockia.platform.shared.application.result.Result;
import com.databit.stockia.platform.shared.application.time.RestaurantClock;
import com.databit.stockia.platform.mlrecommendations.application.commandservices.MlRecommendationsError;
import com.databit.stockia.platform.mlrecommendations.application.internal.commandservices.DemandForecastCommandServiceImpl;
import com.databit.stockia.platform.mlrecommendations.application.internal.outboundservices.DemandModel;
import com.databit.stockia.platform.mlrecommendations.application.internal.outboundservices.WeatherForecastService;
import com.databit.stockia.platform.mlrecommendations.application.internal.outboundservices.acl.ExternalOperationsService;
import com.databit.stockia.platform.mlrecommendations.application.queries.GetTodayWeatherRecommendationsQuery;
import com.databit.stockia.platform.mlrecommendations.application.queryservices.WeatherRecommendationQueryService;
import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.DishWeatherDemand;
import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.ForecastMethod;
import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.IngredientNeed;
import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.TodayWeatherRecommendations;
import com.databit.stockia.platform.mlrecommendations.domain.services.DemandFeatureBuilder;
import com.databit.stockia.platform.mlrecommendations.domain.services.WeatherConditionClassifier;
import com.databit.stockia.platform.mlrecommendations.domain.services.WeatherRecommendationPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * Weather of the day (Open-Meteo) and what to prepare: the demand model is asked twice for today, with
 * today's weather and with the usual weather of the month, and WeatherRecommendationPolicy turns the
 * difference and the profile of each dish into recommendations. Nothing is stored: it is computed for
 * the current day each time.
 */
@Slf4j
@Service
public class WeatherRecommendationQueryServiceImpl implements WeatherRecommendationQueryService {
    private final DemandModel demandModel;
    private final WeatherForecastService weatherForecastService;
    private final ExternalOperationsService externalOperationsService;
    private final RestaurantClock clock;

    public WeatherRecommendationQueryServiceImpl(DemandModel demandModel, WeatherForecastService weatherForecastService,
                                                 ExternalOperationsService externalOperationsService, RestaurantClock clock) {
        this.demandModel = demandModel;
        this.weatherForecastService = weatherForecastService;
        this.externalOperationsService = externalOperationsService;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Result<TodayWeatherRecommendations, CommandFailure> handle(GetTodayWeatherRecommendationsQuery query) {
        var restaurantId = query.restaurantId();
        var plan = externalOperationsService.getPlanLimits(restaurantId);
        if (!plan.demandForecast()) return Result.failure(CommandFailure.of(MlRecommendationsError.PLAN_UPGRADE_REQUIRED, plan.planName()));
        var recipes = externalOperationsService.getActiveRecipes(restaurantId);
        if (recipes.isEmpty()) return Result.failure(CommandFailure.of(MlRecommendationsError.NO_DISHES));
        var today = clock.today();
        var location = externalOperationsService.getRestaurantLocation(restaurantId);
        var weather = weatherForecastService.getDailyForecast(location.latitude(), location.longitude(), today, 1).getFirst();
        var usual = weatherForecastService.getSeasonalNormal(today);
        var condition = WeatherConditionClassifier.classify(weather);

        var sales = externalOperationsService.getDailyUnitsByDish(restaurantId, today.minusDays(DemandFeatureBuilder.HISTORY_DAYS_REQUIRED + 1),
                today.minusDays(1));
        Map<String, Map<LocalDate, Double>> history = new HashMap<>();
        recipes.forEach(recipe -> history.putIfAbsent(recipe.dishName(), new HashMap<>()));
        var daysWithSales = new HashSet<LocalDate>();
        for (var row : sales) {
            daysWithSales.add(row.date());
            var dishHistory = history.get(row.dishName());
            if (dishHistory != null) dishHistory.put(row.date(), (double) row.units());
        }
        var rows = new ArrayList<float[]>();
        for (var recipe : recipes) {
            rows.add(DemandFeatureBuilder.build(history.get(recipe.dishName()), today, weather.tempMaxC(), weather.precipitationMm()));
            rows.add(DemandFeatureBuilder.build(history.get(recipe.dishName()), today, usual.tempMaxC(), usual.precipitationMm()));
        }
        var useModel = demandModel.isReady() && daysWithSales.size() >= DemandForecastCommandServiceImpl.MINIMUM_HISTORY_DAYS;
        float[] predictions = null;
        if (useModel) {
            try {
                predictions = demandModel.predict(rows);
            } catch (RuntimeException exception) {
                log.error("The demand model failed; using the baseline for the weather recommendations", exception);
                useModel = false;
            }
        }
        if (!useModel) {
            predictions = new float[rows.size()];
            for (var index = 0; index < rows.size(); index++) predictions[index] = (float) DemandFeatureBuilder.baseline(rows.get(index));
        }
        var dishes = new ArrayList<DishWeatherDemand>();
        for (var index = 0; index < recipes.size(); index++) {
            var recipe = recipes.get(index);
            List<IngredientNeed> ingredients = recipe.ingredients().stream()
                    .map(line -> new IngredientNeed(line.productKey(), line.itemName(), line.unit(), line.quantityRequired())).toList();
            dishes.add(new DishWeatherDemand(recipe.dishName(), predictions[2 * index], predictions[2 * index + 1], ingredients));
        }
        var items = WeatherRecommendationPolicy.recommend(weather, usual, condition, dishes, externalOperationsService.getUsableStock(restaurantId));
        return Result.success(new TodayWeatherRecommendations(today, condition, weather.tempMaxC(), usual.tempMaxC(), weather.precipitationMm(),
                weather.source(), useModel ? ForecastMethod.MACHINE_LEARNING : ForecastMethod.BASELINE, items));
    }
}
