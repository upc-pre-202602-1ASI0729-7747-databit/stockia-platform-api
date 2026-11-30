package com.databit.stockia.platform.subscriptionpayments.application.commands;

/**
 * Activates the plan paid in a Stripe Checkout Session of this restaurant.
 */
public record ConfirmStripeCheckoutCommand(Long restaurantId, String sessionId) {
}
