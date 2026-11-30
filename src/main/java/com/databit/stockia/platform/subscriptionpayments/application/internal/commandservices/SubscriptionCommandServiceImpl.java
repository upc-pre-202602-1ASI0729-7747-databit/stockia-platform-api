package com.databit.stockia.platform.subscriptionpayments.application.internal.commandservices;

import com.databit.stockia.platform.shared.application.result.CommandFailure;
import com.databit.stockia.platform.shared.application.result.Result;
import com.databit.stockia.platform.shared.application.time.RestaurantClock;
import com.databit.stockia.platform.subscriptionpayments.application.commands.ChangePlanCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commands.ConfirmStripeCheckoutCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commands.CreateDefaultSubscriptionCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commands.StartStripeCheckoutCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commandservices.SubscriptionCommandService;
import com.databit.stockia.platform.subscriptionpayments.application.commandservices.SubscriptionPaymentsError;
import com.databit.stockia.platform.subscriptionpayments.application.internal.outboundservices.PaymentGateway;
import com.databit.stockia.platform.subscriptionpayments.application.internal.outboundservices.PaymentGateway.CheckoutSession;
import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.Plan;
import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.RestaurantSubscription;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PaymentMethod;
import com.databit.stockia.platform.subscriptionpayments.domain.repositories.PlanRepository;
import com.databit.stockia.platform.subscriptionpayments.domain.repositories.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubscriptionCommandServiceImpl implements SubscriptionCommandService {
    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final PaymentGateway paymentGateway;
    private final RestaurantClock clock;

    public SubscriptionCommandServiceImpl(PlanRepository planRepository, SubscriptionRepository subscriptionRepository,
                                          PaymentGateway paymentGateway, RestaurantClock clock) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.paymentGateway = paymentGateway;
        this.clock = clock;
    }

    /**
     * Every new restaurant starts with the free plan (called by the restaurant sign-up).
     */
    @Override
    @Transactional
    public Result<RestaurantSubscription, CommandFailure> handle(CreateDefaultSubscriptionCommand command) {
        var existing = subscriptionRepository.findByRestaurantId(command.restaurantId());
        if (existing.isPresent()) return Result.success(existing.get());
        var plan = planRepository.findFreePlan();
        if (plan.isEmpty()) return Result.failure(CommandFailure.of(SubscriptionPaymentsError.PLAN_NOT_FOUND));
        var subscription = RestaurantSubscription.create(command.restaurantId(), plan.get().getId())
                .activate(plan.get().getId(), PaymentMethod.NONE, clock.today());
        return Result.success(subscriptionRepository.save(subscription));
    }

    /**
     * Free plan, simulated PayPal or simulated Stripe. With the real Stripe gateway, Stripe payments go
     * through the checkout page (StartStripeCheckoutCommand).
     */
    @Override
    @Transactional
    public Result<RestaurantSubscription, CommandFailure> handle(ChangePlanCommand command) {
        var found = planRepository.findById(command.planId());
        if (found.isEmpty()) return Result.failure(CommandFailure.of(SubscriptionPaymentsError.PLAN_NOT_FOUND));
        var plan = found.get();
        if (!plan.isFree() && command.paymentMethod() == PaymentMethod.NONE)
            return Result.failure(CommandFailure.of(SubscriptionPaymentsError.INVALID_PAYMENT_METHOD));
        if (!plan.isFree() && command.paymentMethod() == PaymentMethod.STRIPE && paymentGateway.requiresCheckout())
            return Result.failure(CommandFailure.of(SubscriptionPaymentsError.CHECKOUT_REQUIRED));
        if (!plan.isFree() && !paymentGateway.charge(command.restaurantId(), plan, command.paymentMethod()))
            return Result.failure(CommandFailure.of(SubscriptionPaymentsError.PAYMENT_REJECTED));
        return Result.success(activate(command.restaurantId(), plan, plan.isFree() ? PaymentMethod.NONE : command.paymentMethod()));
    }

    /**
     * Opens the Stripe Checkout page of a paid plan (simulated gateway: the page is the success URL).
     */
    @Override
    public Result<CheckoutSession, CommandFailure> handle(StartStripeCheckoutCommand command) {
        var found = planRepository.findById(command.planId());
        if (found.isEmpty()) return Result.failure(CommandFailure.of(SubscriptionPaymentsError.PLAN_NOT_FOUND));
        var plan = found.get();
        if (plan.isFree()) return Result.failure(CommandFailure.of(SubscriptionPaymentsError.INVALID_PAYMENT_METHOD));
        return paymentGateway.createCheckout(command.restaurantId(), plan, command.successUrl(), command.cancelUrl())
                .map(session -> Result.<CheckoutSession, CommandFailure>success(session))
                .orElseGet(() -> Result.failure(CommandFailure.of(SubscriptionPaymentsError.PAYMENT_PROVIDER_UNAVAILABLE)));
    }

    /**
     * Activates the plan once the provider reports the session of this restaurant as paid.
     */
    @Override
    @Transactional
    public Result<RestaurantSubscription, CommandFailure> handle(ConfirmStripeCheckoutCommand command) {
        var paid = paymentGateway.findPaidCheckout(command.sessionId())
                .filter(checkout -> checkout.restaurantId().equals(command.restaurantId()));
        if (paid.isEmpty()) return Result.failure(CommandFailure.of(SubscriptionPaymentsError.CHECKOUT_NOT_PAID));
        var plan = planRepository.findById(paid.get().planId());
        if (plan.isEmpty()) return Result.failure(CommandFailure.of(SubscriptionPaymentsError.PLAN_NOT_FOUND));
        return Result.success(activate(command.restaurantId(), plan.get(), PaymentMethod.STRIPE));
    }

    private RestaurantSubscription activate(Long restaurantId, Plan plan, PaymentMethod paymentMethod) {
        var subscription = subscriptionRepository.findByRestaurantId(restaurantId)
                .orElseGet(() -> RestaurantSubscription.create(restaurantId, plan.getId()));
        return subscriptionRepository.save(subscription.activate(plan.getId(), paymentMethod, clock.today()));
    }
}
