package com.databit.stockia.platform.subscriptionpayments.domain;

import com.databit.stockia.platform.subscriptionpayments.domain.model.aggregates.Plan;
import com.databit.stockia.platform.subscriptionpayments.domain.model.valueobjects.PlanLimits;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PlanLimitsTest {
    @Test
    void eachPlanOfTheLandingPageHasItsLimits() {
        var esencial = Plan.create("Esencial", BigDecimal.ZERO, List.of(), false).limits();
        var profesional = Plan.create("Profesional", new BigDecimal("39"), List.of(), true).limits();
        var iot = Plan.create("IoT Completo", new BigDecimal("79"), List.of(), false).limits();

        assertThat(esencial).isEqualTo(new PlanLimits(1, 50, false, false));
        assertThat(profesional).isEqualTo(new PlanLimits(5, null, true, false));
        assertThat(iot).isEqualTo(new PlanLimits(null, null, true, true));
    }

    @Test
    void aLimitIsReachedWhenTheCountGetsToTheMaximum() {
        assertThat(PlanLimits.ESENCIAL.allowsUsers(0)).isTrue();
        assertThat(PlanLimits.ESENCIAL.allowsUsers(1)).isFalse();
        assertThat(PlanLimits.ESENCIAL.allowsSupplies(49)).isTrue();
        assertThat(PlanLimits.ESENCIAL.allowsSupplies(50)).isFalse();
        assertThat(PlanLimits.PROFESIONAL.allowsUsers(4)).isTrue();
        assertThat(PlanLimits.PROFESIONAL.allowsUsers(5)).isFalse();
        assertThat(PlanLimits.IOT_COMPLETO.allowsUsers(1000)).isTrue();
    }

    @Test
    void namesAreMatchedWithoutAccentsAndUnknownPaidPlansGetProfesional() {
        assertThat(PlanLimits.of("ESENCIAL", BigDecimal.ZERO)).isEqualTo(PlanLimits.ESENCIAL);
        assertThat(PlanLimits.of("Professional", new BigDecimal("39"))).isEqualTo(PlanLimits.PROFESIONAL);
        assertThat(PlanLimits.of("Plan Gratis", BigDecimal.ZERO)).isEqualTo(PlanLimits.ESENCIAL);
        assertThat(PlanLimits.of("Premium", new BigDecimal("99"))).isEqualTo(PlanLimits.PROFESIONAL);
    }
}
