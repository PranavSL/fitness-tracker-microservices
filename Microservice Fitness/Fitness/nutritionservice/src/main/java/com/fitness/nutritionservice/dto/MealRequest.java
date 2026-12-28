package com.fitness.nutritionservice.dto;

import com.fitness.nutritionservice.model.FoodItem;
import com.fitness.nutritionservice.model.MealType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record MealRequest(
        @NotNull(message = "Date is required") LocalDate date,
        @NotNull(message = "Meal type is required") MealType type,
        @NotEmpty(message = "Add at least one food") @Size(max = 30, message = "At most 30 foods are allowed")
        List<@Valid @NotNull FoodItem> foods) {
}
