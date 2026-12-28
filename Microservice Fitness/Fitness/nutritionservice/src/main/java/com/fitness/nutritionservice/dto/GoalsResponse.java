package com.fitness.nutritionservice.dto;

/** @param isDefault true until the user has set their own goals */
public record GoalsResponse(int kcal, int protein, boolean isDefault) {
}
