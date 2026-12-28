package com.fitness.nutritionservice.model;

import java.util.Collection;

public record Nutrients(int kcal, double protein, double carbs, double fat) {

    public static Nutrients sumOf(Collection<FoodItem> foods) {
        return new Nutrients(
                foods.stream().mapToInt(FoodItem::kcal).sum(),
                round(foods.stream().mapToDouble(FoodItem::protein).sum()),
                round(foods.stream().mapToDouble(FoodItem::carbs).sum()),
                round(foods.stream().mapToDouble(FoodItem::fat).sum()));
    }

    private static double round(double grams) {
        return Math.round(grams * 10) / 10.0;
    }
}
