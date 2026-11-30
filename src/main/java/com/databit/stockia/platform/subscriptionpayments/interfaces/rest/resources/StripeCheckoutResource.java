package com.databit.stockia.platform.subscriptionpayments.interfaces.rest.resources;

/**
 * The Stripe payment page: the web application redirects the administrator to url.
 */
public record StripeCheckoutResource(String sessionId, String url) {
}
