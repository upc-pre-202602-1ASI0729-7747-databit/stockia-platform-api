package com.databit.stockia.platform.recipesmanagement.application.commands;

import java.math.BigDecimal;
import java.util.List;

/**
 * salePrice: menu price of one portion in soles (optional).
 */
public record UpdateRecipeCommand(Long recipeId, Long restaurantId, String dishName, List<RecipeIngredientData> ingredients, BigDecimal salePrice) {
    public UpdateRecipeCommand(Long recipeId, Long restaurantId, String dishName, List<RecipeIngredientData> ingredients) {
        this(recipeId, restaurantId, dishName, ingredients, null);
    }
}
