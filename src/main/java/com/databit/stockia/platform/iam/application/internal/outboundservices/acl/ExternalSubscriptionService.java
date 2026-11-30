package com.databit.stockia.platform.iam.application.internal.outboundservices.acl;

import org.springframework.stereotype.Service;

import com.databit.stockia.platform.subscriptionpayments.interfaces.acl.SubscriptionContextFacade;
import com.databit.stockia.platform.subscriptionpayments.interfaces.acl.SubscriptionContextFacade.PlanLimitsInfo;

/**
 * Anti-corruption layer towards Subscription &amp; Payments: how many users the plan allows.
 * Named bean: Restaurant Registration has another ExternalSubscriptionService.
 */
@Service("iamExternalSubscriptionService")
public class ExternalSubscriptionService {
    private final SubscriptionContextFacade subscriptionContextFacade;

    public ExternalSubscriptionService(SubscriptionContextFacade subscriptionContextFacade) {
        this.subscriptionContextFacade = subscriptionContextFacade;
    }

    public PlanLimitsInfo getPlanLimits(Long restaurantId) {
        return subscriptionContextFacade.getPlanLimits(restaurantId);
    }
}