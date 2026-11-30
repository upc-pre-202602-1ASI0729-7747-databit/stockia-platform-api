package com.databit.stockia.platform.subscriptionpayments.infrastructure.payments;

import com.databit.stockia.platform.subscriptionpayments.application.internal.outboundservices.PaymentGateway;
import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.Plan;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PaymentMethod;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulated checkout (default, local and tests): always approves and logs the charge. Its checkout
 * "page" is the success URL itself, so the web application follows the same flow as with Stripe.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "stockia.payments.provider", havingValue = "simulated", matchIfMissing = true)
public class SimulatedPaymentGateway implements PaymentGateway {
    private final Map<String, PaidCheckout> sessions = new ConcurrentHashMap<>();

    @Override
    public boolean charge(Long restaurantId, Plan plan, PaymentMethod paymentMethod) {
        log.info("Simulated {} charge of S/ {} for plan {} (restaurant {})", paymentMethod, plan.getMonthlyPrice(), plan.getName(), restaurantId);
        return true;
    }

    @Override
    public boolean requiresCheckout() {
        return false;
    }

    @Override
    public Optional<CheckoutSession> createCheckout(Long restaurantId, Plan plan, String successUrl, String cancelUrl) {
        var sessionId = "sim_" + UUID.randomUUID().toString().replace("-", "");
        sessions.put(sessionId, new PaidCheckout(sessionId, restaurantId, plan.getId()));
        log.info("Simulated checkout {} of S/ {} for plan {} (restaurant {})", sessionId, plan.getMonthlyPrice(), plan.getName(), restaurantId);
        return Optional.of(new CheckoutSession(sessionId, successUrl.replace("{CHECKOUT_SESSION_ID}", sessionId)));
    }

    @Override
    public Optional<PaidCheckout> findPaidCheckout(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }
}
