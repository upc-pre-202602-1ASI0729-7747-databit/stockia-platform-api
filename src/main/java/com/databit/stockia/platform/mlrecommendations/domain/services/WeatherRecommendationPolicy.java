package com.databit.stockia.platform.mlrecommendations.domain.services;

import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Weather recommendations of the day. For each active dish:
 * <ol>
 *     <li>Model effect: units the model expects with today's weather against the usual weather of the
 *     month (same history and calendar), so it is what the model learned about temperature and rain.</li>
 *     <li>Thermal adjustment by the dish profile (ThermalProfile): WARM dishes +4% per °C below the usual
 *     maximum and +10% on rainy days; COOL dishes +4% per °C above it and -10% on rainy days (±20% at
 *     most for the temperature).</li>
 *     <li>Expected units = units with today's weather × (1 + adjustment). The change against the usual
 *     units decides the action: +10% or more PREPARE_MORE, -10% or less PREPARE_LESS, otherwise KEEP.</li>
 *     <li>For PREPARE_MORE, the supplies whose usable stock does not cover the expected units.</li>
 * </ol>
 * The largest changes come first.
 */
public final class WeatherRecommendationPolicy {
    public static final double PER_DEGREE = 0.04;
    public static final double MAX_TEMPERATURE_ADJUSTMENT = 0.20;
    public static final double RAIN_ADJUSTMENT = 0.10;
    public static final double RAINY_DAY_MM = 1.0;
    public static final int ACTION_THRESHOLD_PERCENT = 10;
    private static final double MAX_CHANGE = 0.50;

    private WeatherRecommendationPolicy() {
    }

    public static boolean isRainy(DailyWeather weather, String condition) {
        return weather.precipitationMm() >= RAINY_DAY_MM || "RAIN".equals(condition) || "DRIZZLE".equals(condition);
    }

    /**
     * Adjustment of a dish profile for today's weather (0.10 = +10%).
     */
    public static double thermalAdjustment(ThermalProfile profile, double degreesAboveUsual, boolean rainy) {
        var temperature = clamp(PER_DEGREE * degreesAboveUsual, -MAX_TEMPERATURE_ADJUSTMENT, MAX_TEMPERATURE_ADJUSTMENT);
        return switch (profile) {
            case WARM -> -temperature + (rainy ? RAIN_ADJUSTMENT : 0);
            case COOL -> temperature - (rainy ? RAIN_ADJUSTMENT : 0);
            case NEUTRAL -> 0;
        };
    }

    public static List<WeatherRecommendation> recommend(DailyWeather today, DailyWeather usual, String condition, List<DishWeatherDemand> dishes,
                                                        List<ProductStock> stock) {
        var rainy = isRainy(today, condition);
        var degreesAboveUsual = today.tempMaxC() - usual.tempMaxC();
        var result = new ArrayList<WeatherRecommendation>();
        for (var dish : dishes) {
            var profile = ThermalProfile.of(dish.dishName());
            var usualUnits = Math.max(0, dish.unitsWithUsualWeather());
            var modelEffect = (Math.max(0, dish.unitsWithTodayWeather()) - usualUnits) / Math.max(1, usualUnits);
            var adjustment = thermalAdjustment(profile, degreesAboveUsual, rainy);
            var expected = Math.max(0, Math.max(0, dish.unitsWithTodayWeather()) * (1 + adjustment));
            var change = clamp((expected - usualUnits) / Math.max(1, usualUnits), -MAX_CHANGE, MAX_CHANGE);
            var changePercent = (int) Math.round(change * 100);
            var action = changePercent >= ACTION_THRESHOLD_PERCENT ? WeatherAction.PREPARE_MORE
                    : changePercent <= -ACTION_THRESHOLD_PERCENT ? WeatherAction.PREPARE_LESS : WeatherAction.KEEP;
            var expectedUnits = (int) Math.round(usualUnits * (1 + change));
            var supplies = action == WeatherAction.PREPARE_MORE ? shortages(dish, expectedUnits, stock) : List.<String>of();
            result.add(new WeatherRecommendation(dish.dishName(), profile, action, expectedUnits, (int) Math.round(usualUnits), changePercent,
                    reason(profile, degreesAboveUsual, rainy, adjustment, modelEffect), supplies));
        }
        result.sort(Comparator.comparingInt((WeatherRecommendation item) -> Math.abs(item.changePercent())).reversed()
                .thenComparing(WeatherRecommendation::dishName));
        return result;
    }

    /**
     * WARM_DISH_COLD_DAY, WARM_DISH_RAINY_DAY, WARM_DISH_HOT_DAY, COOL_DISH_HOT_DAY, COOL_DISH_COLD_DAY,
     * MODEL_WEATHER_EFFECT or NO_WEATHER_EFFECT.
     */
    static String reason(ThermalProfile profile, double degreesAboveUsual, boolean rainy, double adjustment, double modelEffect) {
        if (adjustment != 0 && Math.abs(adjustment) >= Math.abs(modelEffect)) {
            if (profile == ThermalProfile.WARM) {
                if (rainy && degreesAboveUsual >= 0) return "WARM_DISH_RAINY_DAY";
                return adjustment > 0 ? "WARM_DISH_COLD_DAY" : "WARM_DISH_HOT_DAY";
            }
            return adjustment > 0 ? "COOL_DISH_HOT_DAY" : "COOL_DISH_COLD_DAY";
        }
        return Math.abs(modelEffect) >= 0.05 ? "MODEL_WEATHER_EFFECT" : "NO_WEATHER_EFFECT";
    }

    private static List<String> shortages(DishWeatherDemand dish, int expectedUnits, List<ProductStock> stock) {
        return dish.ingredients().stream().filter(line -> {
            var need = line.quantityPerPortion().multiply(BigDecimal.valueOf(expectedUnits));
            var usable = stock.stream().filter(product -> product.productKey().equals(line.productKey())).map(ProductStock::usableQuantity)
                    .findFirst().orElse(BigDecimal.ZERO);
            return need.compareTo(usable) > 0;
        }).map(IngredientNeed::itemName).toList();
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
