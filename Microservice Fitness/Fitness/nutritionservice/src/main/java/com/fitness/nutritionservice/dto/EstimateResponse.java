package com.fitness.nutritionservice.dto;

import com.fitness.nutritionservice.model.FoodItem;

import java.util.List;

/** An empty list means that no food was recognised. */
public record EstimateResponse(List<FoodItem> foods) {
}
