package com.databit.stockia.platform.subscriptionpayments.application.queries;

/**
 * The plan the restaurant is subscribed to (the free plan when it has no subscription yet).
 */
public record GetCurrentPlanByRestaurantIdQuery(Long restaurantId) {
}

