package com.databit.stockia.platform.recipesmanagement.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.List;

/**
 * price: cost of the ingredients of one portion today; salePrice: menu price (null when not set).
 */
public record RecipeResource(Long id, String dishName, boolean active, List<RecipeIngredientResource> ingredients, BigDecimal price,
                             BigDecimal salePrice) {
}
