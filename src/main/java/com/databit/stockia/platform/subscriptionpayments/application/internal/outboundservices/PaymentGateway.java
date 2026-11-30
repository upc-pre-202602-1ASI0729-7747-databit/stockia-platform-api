package com.databit.stockia.platform.subscriptionpayments.application.internal.outboundservices;

import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.Plan;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PaymentMethod;

import java.util.Optional;

/**
 * Charges a plan. Two implementations: SimulatedPaymentGateway (default, no real money) and
 * StripePaymentGateway (stockia.payments.provider=stripe), which opens a Stripe Checkout page.
 */
public interface PaymentGateway {
    /**
     * A hosted payment page: the web application sends the administrator to checkoutUrl.
     */
    record CheckoutSession(String sessionId, String checkoutUrl) {
    }

    /**
     * A checkout the provider reports as paid, with the restaurant and plan it was opened for.
     */
    record PaidCheckout(String sessionId, Long restaurantId, Long planId) {
    }

    /**
     * Direct charge (simulated Stripe or PayPal).
     */
    boolean charge(Long restaurantId, Plan plan, PaymentMethod paymentMethod);

    /**
     * @return true when Stripe payments must go through the hosted checkout page
     */
    boolean requiresCheckout();

    /**
     * Opens a checkout page for one billing period of the plan.
     *
     * @param successUrl web application URL Stripe returns to; it contains {CHECKOUT_SESSION_ID}
     * @param cancelUrl  web application URL Stripe returns to when the payment is cancelled
     * @return the session, or empty when the provider is not reachable
     */
    Optional<CheckoutSession> createCheckout(Long restaurantId, Plan plan, String successUrl, String cancelUrl);

    /**
     * @return the checkout when it exists and is paid
     */
    Optional<PaidCheckout> findPaidCheckout(String sessionId);
}
