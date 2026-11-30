package com.databit.stockia.platform.mlrecommendations.domain;

import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.*;
import com.databit.stockia.platform.mlrecommendations.domain.services.WeatherRecommendationPolicy;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class WeatherRecommendationPolicyTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 7, 15);

    @Test
    void dishNamesGiveTheirThermalProfile() {
        assertThat(ThermalProfile.of("Chupe de camarones")).isEqualTo(ThermalProfile.WARM);
        assertThat(ThermalProfile.of("Sopa criolla")).isEqualTo(ThermalProfile.WARM);
        assertThat(ThermalProfile.of("Ceviche clásico")).isEqualTo(ThermalProfile.COOL);
        assertThat(ThermalProfile.of("Chicken Caesar Salad")).isEqualTo(ThermalProfile.COOL);
        assertThat(ThermalProfile.of("Lomo Saltado")).isEqualTo(ThermalProfile.NEUTRAL);
        assertThat(ThermalProfile.of("Filete de pescado")).isEqualTo(ThermalProfile.NEUTRAL);
    }

    @Test
    void theThermalAdjustmentFollowsTemperatureAndRain() {
        assertThat(WeatherRecommendationPolicy.thermalAdjustment(ThermalProfile.WARM, -3, false)).isCloseTo(0.12, within(1e-9));
        assertThat(WeatherRecommendationPolicy.thermalAdjustment(ThermalProfile.WARM, -3, true)).isCloseTo(0.22, within(1e-9));
        assertThat(WeatherRecommendationPolicy.thermalAdjustment(ThermalProfile.COOL, 10, false)).isCloseTo(0.20, within(1e-9));
        assertThat(WeatherRecommendationPolicy.thermalAdjustment(ThermalProfile.COOL, 0, true)).isCloseTo(-0.10, within(1e-9));
        assertThat(WeatherRecommendationPolicy.thermalAdjustment(ThermalProfile.NEUTRAL, -8, true)).isZero();
    }

    @Test
    void aColdRainyDayAsksForMoreSoupAndLessCevicheAndChecksTheSupplies() {
        var today = new DailyWeather(TODAY, 16, 2.5, 61, "open-meteo");
        var usual = new DailyWeather(TODAY, 19, 0.25, null, "climatology");
        var fish = new IngredientNeed("fish|kg", "Fish", "kg", new BigDecimal("0.2"));
        var shrimp = new IngredientNeed("shrimp|kg", "Shrimp", "kg", new BigDecimal("0.15"));
        var dishes = List.of(new DishWeatherDemand("Chupe de camarones", 20, 20, List.of(shrimp)),
                new DishWeatherDemand("Ceviche", 30, 30, List.of(fish)),
                new DishWeatherDemand("Lomo Saltado", 40, 40, List.of()));
        var stock = List.of(new ProductStock("shrimp|kg", "Shrimp", "kg", new BigDecimal("2")),
                new ProductStock("fish|kg", "Fish", "kg", new BigDecimal("10")));

        var items = WeatherRecommendationPolicy.recommend(today, usual, "RAIN", dishes, stock);

        assertThat(items).extracting(WeatherRecommendation::dishName).containsExactly("Ceviche", "Chupe de camarones", "Lomo Saltado");
        var chupe = items.get(1);
        assertThat(chupe.action()).isEqualTo(WeatherAction.PREPARE_MORE);
        assertThat(chupe.changePercent()).isEqualTo(22);
        assertThat(chupe.expectedUnits()).isEqualTo(24);
        assertThat(chupe.reason()).isEqualTo("WARM_DISH_COLD_DAY");
        assertThat(chupe.suppliesToCheck()).containsExactly("Shrimp");
        var ceviche = items.getFirst();
        assertThat(ceviche.action()).isEqualTo(WeatherAction.PREPARE_LESS);
        assertThat(ceviche.changePercent()).isEqualTo(-22);
        assertThat(ceviche.reason()).isEqualTo("COOL_DISH_COLD_DAY");
        assertThat(items.get(2).action()).isEqualTo(WeatherAction.KEEP);
        assertThat(items.get(2).reason()).isEqualTo("NO_WEATHER_EFFECT");
    }

    @Test
    void theModelEffectIsKeptForNeutralDishes() {
        var day = new DailyWeather(TODAY, 19, 0.25, null, "climatology");
        var items = WeatherRecommendationPolicy.recommend(day, day, "CLOUDY",
                List.of(new DishWeatherDemand("Lomo Saltado", 46, 40, List.of())), List.of());

        assertThat(items.getFirst().action()).isEqualTo(WeatherAction.PREPARE_MORE);
        assertThat(items.getFirst().changePercent()).isEqualTo(15);
        assertThat(items.getFirst().reason()).isEqualTo("MODEL_WEATHER_EFFECT");
    }
}
