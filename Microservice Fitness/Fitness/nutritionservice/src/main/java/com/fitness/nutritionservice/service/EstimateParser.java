package com.fitness.nutritionservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.nutritionservice.exception.AiResponseException;
import com.fitness.nutritionservice.model.FoodItem;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Turns the AI answer into foods, and rejects numbers that can't be true. */
@Component
@RequiredArgsConstructor
public class EstimateParser {

    private static final int MAX_FOODS = 20;

    private final ObjectMapper mapper;

    private record Answer(List<Food> foods) {
    }

    private record Food(String name, Double grams, Double kcal, Double kcalMin, Double kcalMax,
                        Double protein, Double carbs, Double fat, Double alcohol) {
    }

    public List<FoodItem> parse(String json) {
        Answer answer;
        try {
            answer = mapper.readValue(json, Answer.class);
        } catch (JsonProcessingException e) {
            throw new AiResponseException("The AI answer could not be read", e);
        }
        if (answer == null || answer.foods() == null || answer.foods().size() > MAX_FOODS) {
            throw implausible("no usable food list");
        }
        return answer.foods().stream().map(this::toFoodItem).toList();
    }

    private FoodItem toFoodItem(Food food) {
        if (food == null || food.name() == null || food.name().isBlank()) {
            throw implausible("food without a name");
        }
        double grams = inRange(food.grams(), 1, 5000);
        double kcal = inRange(food.kcal(), 0, 10000);
        double protein = inRange(food.protein(), 0, grams);
        double carbs = inRange(food.carbs(), 0, grams);
        double fat = inRange(food.fat(), 0, grams);
        double alcohol = food.alcohol() == null ? 0 : inRange(food.alcohol(), 0, grams);
        double min = inRange(food.kcalMin(), 0, kcal);
        double max = inRange(food.kcalMax(), kcal, 10000);

        if (protein + carbs + fat + alcohol > grams * 1.05) {
            throw implausible("more nutrients than food");
        }
        // Energy per gram: protein and carbs 4 kcal, fat 9, alcohol 7. Fibre and rounding explain small gaps.
        double fromMacros = 4 * protein + 4 * carbs + 9 * fat + 7 * alcohol;
        if (Math.abs(fromMacros - kcal) > Math.max(40, 0.25 * kcal)) {
            throw implausible("calories don't match the macros");
        }
        String name = food.name().strip();
        return new FoodItem(name.substring(0, Math.min(name.length(), 100)),
                (int) Math.round(grams), (int) Math.round(kcal), (int) Math.round(min), (int) Math.round(max),
                oneDecimal(protein), oneDecimal(carbs), oneDecimal(fat));
    }

    private static double inRange(Double value, double min, double max) {
        if (value == null || !(value >= min && value <= max)) {
            throw implausible("value out of range");
        }
        return value;
    }

    private static double oneDecimal(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static AiResponseException implausible(String reason) {
        return new AiResponseException("The AI estimate was not plausible: " + reason, null);
    }
}
