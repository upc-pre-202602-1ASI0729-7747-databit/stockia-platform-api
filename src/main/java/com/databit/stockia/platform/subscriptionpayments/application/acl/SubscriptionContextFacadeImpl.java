package com.databit.stockia.platform.subscriptionpayments.application.acl;

import com.databit.stockia.platform.shared.application.time.RestaurantClock;
import com.databit.stockia.platform.subscriptionpayments.application.commands.CreateDefaultSubscriptionCommand;
import com.databit.stockia.platform.subscriptionpayments.application.commandservices.SubscriptionCommandService;
import com.databit.stockia.platform.subscriptionpayments.application.queries.GetCurrentPlanByRestaurantIdQuery;
import com.databit.stockia.platform.subscriptionpayments.application.queryservices.SubscriptionQueryService;
import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.RestaurantSubscription;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PaymentMethod;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PlanLimits;
import com.databit.stockia.platform.subscriptionpayments.domain.repositories.PlanRepository;
import com.databit.stockia.platform.subscriptionpayments.domain.repositories.SubscriptionRepository;
import com.databit.stockia.platform.subscriptionpayments.interfaces.acl.SubscriptionContextFacade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SubscriptionContextFacadeImpl implements SubscriptionContextFacade {
    private final SubscriptionCommandService subscriptionCommandService;
    private final SubscriptionQueryService subscriptionQueryService;
    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final RestaurantClock clock;

    public SubscriptionContextFacadeImpl(SubscriptionCommandService subscriptionCommandService, SubscriptionQueryService subscriptionQueryService,
                                         PlanRepository planRepository, SubscriptionRepository subscriptionRepository, RestaurantClock clock) {
        this.subscriptionCommandService = subscriptionCommandService;
        this.subscriptionQueryService = subscriptionQueryService;
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.clock = clock;
    }

    @Override
    public Long createDefaultSubscription(Long restaurantId) {
        return subscriptionCommandService.handle(new CreateDefaultSubscriptionCommand(restaurantId))
                .fold(subscription -> subscription.getId(), failure -> {
                    throw new IllegalStateException("No free plan: " + failure.error().code());
                });
    }

    @Override
    @Transactional(readOnly = true)
    public PlanLimitsInfo getPlanLimits(Long restaurantId) {
        var plan = subscriptionQueryService.handle(new GetCurrentPlanByRestaurantIdQuery(restaurantId));
        var limits = plan.map(found -> found.limits()).orElse(PlanLimits.ESENCIAL);
        return new PlanLimitsInfo(plan.map(found -> found.getName()).orElse("Esencial"), limits.maxUsers(), limits.maxSupplies(),
                limits.demandForecast(), limits.iotSensors());
    }

    @Override
    @Transactional
    public boolean assignPlanWithoutPayment(Long restaurantId, String planName) {
        var plan = planRepository.findAll().stream().filter(candidate -> candidate.getName().equalsIgnoreCase(planName)).findFirst();
        if (plan.isEmpty()) return false;
        var subscription = subscriptionRepository.findByRestaurantId(restaurantId)
                .orElseGet(() -> RestaurantSubscription.create(restaurantId, plan.get().getId()));
        subscriptionRepository.save(subscription.activate(plan.get().getId(), PaymentMethod.NONE, clock.today()));
        return true;
    }
}
