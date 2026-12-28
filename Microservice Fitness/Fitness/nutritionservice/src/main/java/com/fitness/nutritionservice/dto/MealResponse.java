package com.fitness.nutritionservice.dto;

import com.fitness.nutritionservice.model.FoodItem;
import com.fitness.nutritionservice.model.Meal;
import com.fitness.nutritionservice.model.MealType;
import com.fitness.nutritionservice.model.Nutrients;

import java.util.List;

public record MealResponse(String id, String date, MealType type, List<FoodItem> foods, Nutrients totals) {

    public static MealResponse from(Meal meal) {
        return new MealResponse(meal.getId(), meal.getDate(), meal.getType(), meal.getFoods(),
                Nutrients.sumOf(meal.getFoods()));
    }
}
