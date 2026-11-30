package com.databit.stockia.platform.analyticsdashboard.interfaces.rest;

import com.databit.stockia.platform.shared.application.security.CurrentUserProvider;
import com.databit.stockia.platform.shared.interfaces.rest.transform.ProblemDetails;
import com.databit.stockia.platform.analyticsdashboard.application.queries.GetDashboardSummaryQuery;
import com.databit.stockia.platform.analyticsdashboard.application.queries.GetEarningsQuery;
import com.databit.stockia.platform.analyticsdashboard.application.queries.GetWeeklySavingsQuery;
import com.databit.stockia.platform.analyticsdashboard.application.queryservices.DashboardQueryService;
import com.databit.stockia.platform.analyticsdashboard.domain.model.valueobjects.EarningsPeriod;
import com.databit.stockia.platform.analyticsdashboard.interfaces.rest.resources.DashboardSummaryResource;
import com.databit.stockia.platform.analyticsdashboard.interfaces.rest.resources.WeeklySavingsResource;
import com.databit.stockia.platform.analyticsdashboard.interfaces.rest.transform.DashboardResourceMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

/**
 * Business dashboard (C4: Metrics View Updater, Earnings Calculator and Weekly Savings Calculator).
 */
@RestController
@RequestMapping(value = "/api/v1/dashboard", produces = APPLICATION_JSON_VALUE)
@Tag(name = "Dashboard", description = "Business dashboard")
public class DashboardController {
    private final DashboardQueryService dashboardQueryService;
    private final CurrentUserProvider currentUser;
    private final MessageSource messageSource;

    public DashboardController(DashboardQueryService dashboardQueryService, CurrentUserProvider currentUser, MessageSource messageSource) {
        this.dashboardQueryService = dashboardQueryService;
        this.currentUser = currentUser;
        this.messageSource = messageSource;
    }

    @Operation(summary = "KPIs of the restaurant")
    @GetMapping("summary")
    public DashboardSummaryResource getDashboardSummary() {
        return DashboardResourceMapper.toResourceFromValue(dashboardQueryService.handle(new GetDashboardSummaryQuery(currentUser.requireRestaurantId())));
    }

    @Operation(summary = "Earnings (Administrator)", description = "Sales at menu price, ingredient cost and gross profit of today (DAY), "
            + "the last 7 days (WEEK) or the last 30 days (MONTH), compared with the previous period")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("earnings")
    public ResponseEntity<?> getEarnings(@RequestParam(defaultValue = "WEEK") String period) {
        var parsed = EarningsPeriod.parse(period);
        if (parsed.isEmpty()) return ProblemDetails.response(HttpStatus.BAD_REQUEST, "InvalidPeriod",
                messageSource.getMessage("dashboard.error.InvalidPeriod", null, LocaleContextHolder.getLocale()));
        return ResponseEntity.ok(DashboardResourceMapper.toResourceFromValue(
                dashboardQueryService.handle(new GetEarningsQuery(currentUser.requireRestaurantId(), parsed.get()))));
    }

    @Operation(summary = "Weekly savings (Administrator)", description = "Estimated savings of the last 7 days: stock used before it expired "
            + "and less waste than the previous week")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("weekly-savings")
    public WeeklySavingsResource getWeeklySavings() {
        return DashboardResourceMapper.toResourceFromValue(dashboardQueryService.handle(new GetWeeklySavingsQuery(currentUser.requireRestaurantId())));
    }
}
