package com.databit.stockia.platform.subscriptionpayments.application.commands;

/**
 * Opens a Stripe Checkout page to pay one month of a plan of the catalog.
 *
 * @param successUrl web application URL that receives session_id={CHECKOUT_SESSION_ID}
 * @param cancelUrl  web application URL used when the administrator cancels the payment
 */
public record StartStripeCheckoutCommand(Long restaurantId, Long planId, String successUrl, String cancelUrl) {
}

