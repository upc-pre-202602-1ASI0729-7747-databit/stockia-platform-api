package com.databit.stockia.platform.mlrecommendations.interfaces.rest;

import com.databit.stockia.platform.shared.application.security.CurrentUserProvider;
import com.databit.stockia.platform.mlrecommendations.application.queries.GetTodayWeatherRecommendationsQuery;
import com.databit.stockia.platform.mlrecommendations.application.queryservices.WeatherRecommendationQueryService;
import com.databit.stockia.platform.mlrecommendations.interfaces.rest.transform.MlRecommendationsHttpResponseMapper;
import com.databit.stockia.platform.mlrecommendations.interfaces.rest.transform.WeatherRecommendationResourceMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

/**
 * Recommendations from today's weather (Open-Meteo) and the demand model.
 */
@RestController
@RequestMapping(value = "/api/v1/weather-recommendations", produces = APPLICATION_JSON_VALUE)
@Tag(name = "Weather Recommendations", description = "What to prepare today according to the weather")
public class WeatherRecommendationsController {
    private final WeatherRecommendationQueryService queryService;
    private final CurrentUserProvider currentUser;
    private final MessageSource messageSource;

    public WeatherRecommendationsController(WeatherRecommendationQueryService queryService, CurrentUserProvider currentUser,
                                            MessageSource messageSource) {
        this.queryService = queryService;
        this.currentUser = currentUser;
        this.messageSource = messageSource;
    }

    @Operation(summary = "Weather recommendations of today", description = "Today's weather against the usual weather of the month and, "
            + "for each dish, whether to prepare more, less or the same (Profesional and IoT Completo plans)")
    @GetMapping("today")
    public ResponseEntity<?> getTodayWeatherRecommendations() {
        var result = queryService.handle(new GetTodayWeatherRecommendationsQuery(currentUser.requireRestaurantId()));
        return MlRecommendationsHttpResponseMapper.toResponseEntity(result, messageSource,
                value -> ResponseEntity.ok(WeatherRecommendationResourceMapper.toResourceFromValue(value)));
    }
}
