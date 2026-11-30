package com.databit.stockia.platform.mlrecommendations.domain.model.valueobjects;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/**
 * How a dish relates to the temperature, read from its name: WARM dishes (soups, stews, hot drinks)
 * sell more on cold or rainy days and COOL dishes (ceviche, salads, cold drinks) on hot days.
 */
public enum ThermalProfile {
    WARM,
    COOL,
    NEUTRAL;

    private static final List<String> WARM_WORDS = List.of("sopa", "caldo", "chupe", "aguadito", "sudado", "guiso", "estofado", "seco",
            "cau cau", "carapulcra", "menestron", "parihuela", "chocolate", "cafe", "infusion", "soup", "stew", "broth", "chowder",
            "ramen", "coffee", "hot chocolate", "tea");
    private static final List<String> COOL_WORDS = List.of("ceviche", "cebiche", "tiradito", "leche de tigre", "causa", "ensalada",
            "limonada", "chicha", "jugo", "helado", "raspadilla", "granizado", "frappe", "salad", "lemonade", "juice", "ice cream",
            "smoothie", "poke");

    public static ThermalProfile of(String dishName) {
        var text = " " + Normalizer.normalize(dishName == null ? "" : dishName, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim() + " ";
        if (WARM_WORDS.stream().anyMatch(word -> text.contains(" " + word + " "))) return WARM;
        if (COOL_WORDS.stream().anyMatch(word -> text.contains(" " + word + " "))) return COOL;
        return NEUTRAL;
    }
}
