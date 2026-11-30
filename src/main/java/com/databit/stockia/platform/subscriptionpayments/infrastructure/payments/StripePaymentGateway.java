package com.databit.stockia.platform.subscriptionpayments.infrastructure.payments;

import com.databit.stockia.platform.subscriptionpayments.application.internal.outboundservices.PaymentGateway;
import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.Plan;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PaymentMethod;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.RoundingMode;
import java.util.Optional;

/**
 * Stripe Checkout (https://docs.stripe.com/api/checkout/sessions) through its REST API: one payment of
 * the monthly price in soles. The secret key only lives in the environment (STOCKIA_STRIPE_SECRET_KEY);
 * use a test key (sk_test_...) and the card 4242 4242 4242 4242.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "stockia.payments.provider", havingValue = "stripe")
public class StripePaymentGateway implements PaymentGateway {
    private static final String CHECKOUT_SESSIONS = "/v1/checkout/sessions";

    private final RestClient restClient;
    private final String currency;

    public StripePaymentGateway(@Value("${stockia.payments.stripe.secret-key:}") String secretKey,
                                @Value("${stockia.payments.stripe.api-url:https://api.stripe.com}") String apiUrl,
                                @Value("${stockia.payments.stripe.currency:pen}") String currency) {
        if (secretKey.isBlank()) throw new IllegalStateException("Set STOCKIA_STRIPE_SECRET_KEY to use stockia.payments.provider=stripe");
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(5000);
        requestFactory.setReadTimeout(10000);
        this.restClient = RestClient.builder().baseUrl(apiUrl).requestFactory(requestFactory)
                .defaultHeaders(headers -> headers.setBasicAuth(secretKey, "")).build();
        this.currency = currency;
    }

    /**
     * With Stripe enabled a paid plan is only activated by a paid Checkout Session.
     */
    @Override
    public boolean charge(Long restaurantId, Plan plan, PaymentMethod paymentMethod) {
        return paymentMethod == PaymentMethod.PAYPAL;
    }

    @Override
    public boolean requiresCheckout() {
        return true;
    }

    @Override
    public Optional<CheckoutSession> createCheckout(Long restaurantId, Plan plan, String successUrl, String cancelUrl) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("mode", "payment");
        form.add("success_url", successUrl);
        form.add("cancel_url", cancelUrl);
        form.add("client_reference_id", restaurantId.toString());
        form.add("metadata[restaurantId]", restaurantId.toString());
        form.add("metadata[planId]", plan.getId().toString());
        form.add("line_items[0][quantity]", "1");
        form.add("line_items[0][price_data][currency]", currency);
        form.add("line_items[0][price_data][unit_amount]",
                plan.getMonthlyPrice().movePointRight(2).setScale(0, RoundingMode.HALF_UP).toPlainString());
        form.add("line_items[0][price_data][product_data][name]", "StockIA " + plan.getName() + " (30 days)");
        try {
            var body = restClient.post().uri(CHECKOUT_SESSIONS).contentType(MediaType.APPLICATION_FORM_URLENCODED).body(form)
                    .retrieve().body(JsonNode.class);
            if (body == null || !body.hasNonNull("id") || !body.hasNonNull("url")) return Optional.empty();
            return Optional.of(new CheckoutSession(body.get("id").asText(), body.get("url").asText()));
        } catch (RestClientException exception) {
            log.error("Stripe did not create the checkout session: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<PaidCheckout> findPaidCheckout(String sessionId) {
        if (sessionId == null || !sessionId.matches("cs_[A-Za-z0-9_]+")) return Optional.empty();
        try {
            var body = restClient.get().uri(CHECKOUT_SESSIONS + "/{id}", sessionId)
                    .retrieve().body(JsonNode.class);
            if (body == null || !"paid".equals(body.path("payment_status").asText())) return Optional.empty();
            var metadata = body.path("metadata");
            return Optional.of(new PaidCheckout(sessionId, Long.valueOf(metadata.path("restaurantId").asText()),
                    Long.valueOf(metadata.path("planId").asText())));
        } catch (RestClientException | NumberFormatException exception) {
            log.warn("Stripe checkout session {} could not be read: {}", sessionId, exception.getMessage());
            return Optional.empty();
        }
    }
}

