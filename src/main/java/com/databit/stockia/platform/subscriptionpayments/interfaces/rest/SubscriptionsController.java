package com.databit.stockia.platform.subscriptionpayments.interfaces.rest;

import com.databit.stockia.platform.shared.application.security.CurrentUserProvider;
import com.databit.stockia.platform.shared.domain.model.valueobjects.EnumCodes;
import com.databit.stockia.platform.shared.interfaces.rest.transform.ProblemDetails;
import com.databit.stockia.platform.subscriptionpayments.application.commands.ChangePlanCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commands.ConfirmStripeCheckoutCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commands.StartStripeCheckoutCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commandservices.SubscriptionCommandService;
import com.databit.stockia.platform.subscriptionpayments.application.queries.GetCurrentPlanByRestaurantIdQuery;
import com.databit.stockia.platform.subscriptionpayments.application.queries.GetSubscriptionByRestaurantIdQuery;
import com.databit.stockia.platform.subscriptionpayments.application.queryservices.SubscriptionQueryService;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PaymentMethod;
import com.databit.stockia.platform.subscriptionpayments.interfaces.rest.resources.ChangePlanResource;
import com.databit.stockia.platform.subscriptionpayments.interfaces.rest.resources.StartStripeCheckoutResource;
import com.databit.stockia.platform.subscriptionpayments.interfaces.rest.transform.SubscriptionPaymentsHttpResponseMapper;
import com.databit.stockia.platform.subscriptionpayments.interfaces.rest.transform.SubscriptionResourceMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

/**
 * Subscription type, plan limits and upgrade plan (Stripe Checkout): Administrator only, except the
 * limits, which every member reads.
 */
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping(value = "/api/v1/subscriptions", produces = APPLICATION_JSON_VALUE)
@Tag(name = "Subscriptions", description = "Subscription of the restaurant (Administrator)")
public class SubscriptionsController {
    private static final String PLANS_PAGE = "/app/settings/plans";

    private final SubscriptionCommandService subscriptionCommandService;
    private final SubscriptionQueryService subscriptionQueryService;
    private final CurrentUserProvider currentUser;
    private final MessageSource messageSource;
    private final String webAppUrl;

    public SubscriptionsController(SubscriptionCommandService subscriptionCommandService, SubscriptionQueryService subscriptionQueryService,
                                   CurrentUserProvider currentUser, MessageSource messageSource,
                                   @Value("${stockia.payments.web-app-url:http://localhost:4200}") String webAppUrl) {
        this.subscriptionCommandService = subscriptionCommandService;
        this.subscriptionQueryService = subscriptionQueryService;
        this.currentUser = currentUser;
        this.messageSource = messageSource;
        this.webAppUrl = webAppUrl.replaceAll("/+$", "");
    }

    @Operation(summary = "Get the current subscription")
    @GetMapping("current")
    public ResponseEntity<?> getCurrentSubscription() {
        return subscriptionQueryService.handle(new GetSubscriptionByRestaurantIdQuery(currentUser.requireRestaurantId()))
                .<ResponseEntity<?>>map(subscription -> ResponseEntity.ok(SubscriptionResourceMapper.toResourceFromEntity(subscription)))
                .orElseGet(() -> problem(HttpStatus.NOT_FOUND, "SubscriptionNotFound", "subscription.error.SubscriptionNotFound"));
    }

    @Operation(summary = "Get the limits of the current plan", description = "Users, supplies and features allowed (any member)")
    @PreAuthorize("isAuthenticated()")
    @GetMapping("current/limits")
    public ResponseEntity<?> getCurrentPlanLimits() {
        return subscriptionQueryService.handle(new GetCurrentPlanByRestaurantIdQuery(currentUser.requireRestaurantId()))
                .<ResponseEntity<?>>map(plan -> ResponseEntity.ok(SubscriptionResourceMapper.toLimitsResourceFromEntity(plan)))
                .orElseGet(() -> problem(HttpStatus.NOT_FOUND, "PlanNotFound", "subscription.error.PlanNotFound"));
    }

    @Operation(summary = "Choose a plan", description = "Free plan or simulated PayPal. With Stripe enabled, pay with POST /stripe-checkout")
    @PostMapping
    public ResponseEntity<?> changePlan(@Valid @RequestBody ChangePlanResource resource) {
        var paymentMethod = EnumCodes.parse(PaymentMethod.class, resource.paymentMethod());
        if (paymentMethod.isEmpty()) return problem(HttpStatus.BAD_REQUEST, "InvalidPaymentMethod", "subscription.error.InvalidPaymentMethod");
        var result = subscriptionCommandService.handle(new ChangePlanCommand(currentUser.requireRestaurantId(), resource.planId(), paymentMethod.get()));
        return SubscriptionPaymentsHttpResponseMapper.toResponseEntity(result, messageSource,
                subscription -> ResponseEntity.ok(SubscriptionResourceMapper.toResourceFromEntity(subscription)));
    }

    @Operation(summary = "Start a Stripe Checkout", description = "Returns the URL of the Stripe payment page (test mode: card 4242 4242 4242 4242)")
    @PostMapping("stripe-checkout")
    public ResponseEntity<?> startStripeCheckout(@Valid @RequestBody StartStripeCheckoutResource resource) {
        var command = new StartStripeCheckoutCommand(currentUser.requireRestaurantId(), resource.planId(),
                webAppUrl + PLANS_PAGE + "?checkout=success&session_id={CHECKOUT_SESSION_ID}", webAppUrl + PLANS_PAGE + "?checkout=cancelled");
        return SubscriptionPaymentsHttpResponseMapper.toResponseEntity(subscriptionCommandService.handle(command), messageSource,
                session -> ResponseEntity.ok(SubscriptionResourceMapper.toResourceFromValue(session)));
    }

    @Operation(summary = "Confirm a Stripe Checkout", description = "Activates the plan when Stripe reports the session as paid")
    @PostMapping("stripe-checkout/{sessionId}/confirmation")
    public ResponseEntity<?> confirmStripeCheckout(@PathVariable String sessionId) {
        var result = subscriptionCommandService.handle(new ConfirmStripeCheckoutCommand(currentUser.requireRestaurantId(), sessionId));
        return SubscriptionPaymentsHttpResponseMapper.toResponseEntity(result, messageSource,
                subscription -> ResponseEntity.ok(SubscriptionResourceMapper.toResourceFromEntity(subscription)));
    }

    private ResponseEntity<?> problem(HttpStatus status, String title, String key) {
        return ProblemDetails.response(status, title, messageSource.getMessage(key, null, LocaleContextHolder.getLocale()));
    }
}
