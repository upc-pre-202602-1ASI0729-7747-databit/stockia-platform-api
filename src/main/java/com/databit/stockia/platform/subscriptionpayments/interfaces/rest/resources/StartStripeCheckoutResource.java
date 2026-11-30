package com.databit.stockia.platform.subscriptionpayments.interfaces.rest.resources;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * The paid plan to buy with Stripe Checkout.
 */
public record StartStripeCheckoutResource(@NotNull(message = "{validation.required}") @Min(value = 1, message = "{validation.min}") Long planId) {
}
