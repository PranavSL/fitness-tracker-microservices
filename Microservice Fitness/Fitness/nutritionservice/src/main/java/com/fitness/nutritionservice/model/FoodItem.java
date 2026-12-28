package com.fitness.nutritionservice.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Macros are in grams. The kcal range is only set for AI estimates. */
public record FoodItem(
        @NotBlank(message = "Food name is required") @Size(max = 100, message = "Food name is too long") String name,
        @NotNull(message = "Grams are required") @Min(1) @Max(5000) Integer grams,
        @NotNull(message = "Calories are required") @Min(0) @Max(10000) Integer kcal,
        @Min(0) @Max(10000) Integer kcalMin,
        @Min(0) @Max(10000) Integer kcalMax,
        @Min(0) @Max(5000) double protein,
        @Min(0) @Max(5000) double carbs,
        @Min(0) @Max(5000) double fat) {
}
