package com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Period of the earnings card: today, the last 7 days or the last 30 days (today included), each
 * compared with the period of the same length right before it.
 */
public enum EarningsPeriod {
    DAY(1),
    WEEK(7),
    MONTH(30);

    private final int days;

    EarningsPeriod(int days) {
        this.days = days;
    }

    public int days() {
        return days;
    }

    public static Optional<EarningsPeriod> parse(String value) {
        if (value == null) return Optional.empty();
        return Arrays.stream(values()).filter(period -> period.name().equals(value.trim().toUpperCase(Locale.ROOT))).findFirst();
    }
}
