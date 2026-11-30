package com.databit.stockia.platform.mlrecommendations.application.internal.outboundservices;

import com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects.DailyWeather;

import java.time.LocalDate;
import java.util.List;

/**
 * Daily weather forecast (Open-Meteo, with Lima climatology as fallback).
 */
public interface WeatherForecastService {
    /**
     * @param days 1 to 31; days beyond what the provider forecasts (16) come from the climatology
     */
    List<DailyWeather> getDailyForecast(double latitude, double longitude, LocalDate from, int days);

    /**
     * @return the usual weather of that date (monthly climatology), to compare today's weather with
     */
    DailyWeather getSeasonalNormal(LocalDate date);
}
