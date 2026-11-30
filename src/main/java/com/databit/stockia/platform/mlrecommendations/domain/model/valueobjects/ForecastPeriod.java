package com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Horizon of a demand forecast chosen in the web application: today, the next 7 days or the next 30.
 * Days after the 7th are forecast recursively (the projection of each day feeds the lags of the next).
 */
public enum ForecastPeriod {
    DAY(1),
    WEEK(7),
    MONTH(30);

    /**
     * Largest horizon accepted by POST /demand-forecasts.
     */
    public static final int MAX_DAYS = 31;

    private final int days;

    ForecastPeriod(int days) {
        this.days = days;
    }

    public int days() {
        return days;
    }

    public static Optional<ForecastPeriod> parse(String value) {
        if (value == null) return Optional.empty();
        return Arrays.stream(values()).filter(period -> period.name().equals(value.trim().toUpperCase(Locale.ROOT))).findFirst();
    }
}
