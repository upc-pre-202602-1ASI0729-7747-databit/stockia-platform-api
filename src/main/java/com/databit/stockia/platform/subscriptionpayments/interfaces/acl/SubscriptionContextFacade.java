package com.databit.stockia.platform.subscriptionpayments.interfaces.acl;

/**
 * What other bounded contexts may ask Subscription &amp; Payments.
 */
public interface SubscriptionContextFacade {
    /**
     * Limits of the plan of a restaurant; a null maximum means unlimited.
     */
    record PlanLimitsInfo(String planName, Integer maxUsers, Integer maxSupplies, boolean demandForecast, boolean iotSensors) {
        public boolean allowsUsers(long currentUsers) {
            return maxUsers == null || currentUsers < maxUsers;
        }

        public boolean allowsSupplies(long currentSupplies) {
            return maxSupplies == null || currentSupplies < maxSupplies;
        }
    }

    /**
     * Gives a new restaurant the free plan (restaurant sign-up).
     *
     * @return the subscription id
     * @throws IllegalStateException when there is no free plan
     */
    Long createDefaultSubscription(Long restaurantId);

    /**
     * Users, supplies and features the current plan of the restaurant allows (IAM, Stock Management
     * and ML &amp; Recommendations check them).
     */
    PlanLimitsInfo getPlanLimits(Long restaurantId);

    /**
     * Activates a plan of the catalog by name without a payment (demo data only).
     *
     * @return false when the plan does not exist
     */
    boolean assignPlanWithoutPayment(Long restaurantId, String planName);
}
