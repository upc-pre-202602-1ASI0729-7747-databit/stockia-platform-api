package com.databit.stockia.platform.recipesmanagement.interfaces.rest.resources;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * salePrice: menu price of one portion in soles (optional; the dashboard estimates it while missing).
 */
public record SaveRecipeResource(@NotBlank(message = "{validation.required}") @Size(max = 120, message = "{validation.maxLength}") String dishName,
                                 @NotEmpty(message = "{validation.required}") List<@Valid SaveRecipeIngredientResource> ingredients,
                                 @DecimalMin(value = "0.0", message = "{validation.min}") BigDecimal salePrice) {
}
