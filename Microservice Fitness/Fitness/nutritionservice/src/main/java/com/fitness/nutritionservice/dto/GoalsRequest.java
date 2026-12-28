package com.fitness.nutritionservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** The lower limit is deliberate: the app shouldn't support extreme diets. */
public record GoalsRequest(
        @NotNull(message = "Daily calories are required")
        @Min(value = 1200, message = "Daily calories can't be below 1200")
        @Max(value = 6000, message = "Daily calories can't exceed 6000") Integer kcal,
        @NotNull(message = "Daily protein is required")
        @Min(value = 20, message = "Daily protein can't be below 20 g")
        @Max(value = 400, message = "Daily protein can't exceed 400 g") Integer protein) {
}
