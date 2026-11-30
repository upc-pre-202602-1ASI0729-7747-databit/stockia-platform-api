package com.databit.stockia.platform.subscriptionpayments.interfaces.rest.resources;

/**
 * Limits of the current plan; maxUsers and maxSupplies are null when unlimited.
 */
public record PlanLimitsResource(String planName, Integer maxUsers, Integer maxSupplies, boolean demandForecast,
                                 boolean iotSensors) {
}
