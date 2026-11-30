package com.databit.stockia.platform.recipesmanagement.application.commands;

import java.math.BigDecimal;
import java.util.List;

/**
 * salePrice: menu price of one portion in soles (optional).
 */
public record CreateRecipeCommand(Long restaurantId, String dishName, List<RecipeIngredientData> ingredients, BigDecimal salePrice) {
    public CreateRecipeCommand(Long restaurantId, String dishName, List<RecipeIngredientData> ingredients) {
        this(restaurantId, dishName, ingredients, null);
    }
}
