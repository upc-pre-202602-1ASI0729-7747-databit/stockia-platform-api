package com.databit.stockia.platform.iam.application.internal.outboundservices.acl;

import com.databit.stockia.platform.subscriptionpayments.interfaces.acl.SubscriptionContextFacade;
import com.databit.stockia.platform.subscriptionpayments.interfaces.acl.SubscriptionContextFacade.PlanLimitsInfo;
import org.springframework.stereotype.Service;

/**
 * Anti-corruption layer towards Subscription &amp; Payments: how many users the plan allows.
 */
@Service
public class ExternalSubscriptionService {
    private final SubscriptionContextFacade subscriptionContextFacade;

    public ExternalSubscriptionService(SubscriptionContextFacade subscriptionContextFacade) {
        this.subscriptionContextFacade = subscriptionContextFacade;
    }

    public PlanLimitsInfo getPlanLimits(Long restaurantId) {
        return subscriptionContextFacade.getPlanLimits(restaurantId);
    }
}
