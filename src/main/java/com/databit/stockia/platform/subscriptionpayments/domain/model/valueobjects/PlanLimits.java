package com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;

/**
 * What a plan allows, as published on the landing page: Esencial (1 user, 50 supplies, no AI),
 * Profesional (5 users, unlimited supplies, AI forecast and recommendations) and IoT Completo
 * (unlimited users, AI and IoT sensors). A null limit means unlimited.
 *
 * @param maxUsers          members of the team, the administrator included
 * @param maxSupplies       different supplies (name and unit) in the inventory
 * @param demandForecast    AI demand forecast, weather and purchase recommendations
 * @param iotSensors        IoT sensors of the kitchen
 */
public record PlanLimits(Integer maxUsers, Integer maxSupplies, boolean demandForecast, boolean iotSensors) {
    public static final PlanLimits ESENCIAL = new PlanLimits(1, 50, false, false);
    public static final PlanLimits PROFESIONAL = new PlanLimits(5, null, true, false);
    public static final PlanLimits IOT_COMPLETO = new PlanLimits(null, null, true, true);

    /**
     * @return the limits of a plan of the catalog by its name; an unknown paid plan gets Profesional
     */
    public static PlanLimits of(String planName, BigDecimal monthlyPrice) {
        var key = Normalizer.normalize(planName == null ? "" : planName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").trim().toLowerCase(Locale.ROOT);
        if (key.startsWith("iot")) return IOT_COMPLETO;
        if (key.startsWith("profesional") || key.startsWith("professional")) return PROFESIONAL;
        if (key.startsWith("esencial") || key.startsWith("essential")) return ESENCIAL;
        return monthlyPrice == null || monthlyPrice.signum() == 0 ? ESENCIAL : PROFESIONAL;
    }

    public boolean allowsUsers(long currentUsers) {
        return maxUsers == null || currentUsers < maxUsers;
    }

    public boolean allowsSupplies(long currentSupplies) {
        return maxSupplies == null || currentSupplies < maxSupplies;
    }
}

