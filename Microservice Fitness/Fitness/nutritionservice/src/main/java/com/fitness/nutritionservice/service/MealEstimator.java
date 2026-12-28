package com.fitness.nutritionservice.service;

import com.fitness.nutritionservice.exception.AiResponseException;
import com.fitness.nutritionservice.exception.InvalidEstimateRequestException;
import com.fitness.nutritionservice.gemini.GeminiClient;
import com.fitness.nutritionservice.model.FoodItem;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

/** Estimates foods, portions and macros. The photo is passed on to Gemini and never stored. */
@Service
@RequiredArgsConstructor
@Slf4j
public class MealEstimator {

    private static final int MAX_DESCRIPTION = 500;

    private static final String PROMPT = """
            Estimate the nutrition of the meal in the photo and/or description.
            List each food separately. For each one give:
            - name: short, in English
            - grams: the portion that is visible or described
            - kcal, and kcalMin/kcalMax as an honest range. Widen it when portion size, oil or sauces are unclear
            - protein, carbs, fat and alcohol in grams, for this portion
            The calories must match the macros. Count oil, butter and dressing that the dish is usually made with.
            If the description gives amounts, use them. If there is no food, return an empty list.
            """;

    private static final Map<String, Object> NUMBER = Map.of("type", "NUMBER");
    private static final Map<String, Object> SCHEMA = Map.of(
            "type", "OBJECT",
            "required", List.of("foods"),
            "properties", Map.of("foods", Map.of(
                    "type", "ARRAY",
                    "items", Map.of(
                            "type", "OBJECT",
                            "required", List.of("name", "grams", "kcal", "kcalMin", "kcalMax",
                                    "protein", "carbs", "fat", "alcohol"),
                            "properties", Map.of(
                                    "name", Map.of("type", "STRING"),
                                    "grams", NUMBER, "kcal", NUMBER, "kcalMin", NUMBER, "kcalMax", NUMBER,
                                    "protein", NUMBER, "carbs", NUMBER, "fat", NUMBER, "alcohol", NUMBER)))));

    private final GeminiClient gemini;
    private final EstimateParser parser;

    public List<FoodItem> estimate(byte[] photo, String description) {
        boolean hasPhoto = photo != null && photo.length > 0;
        boolean hasDescription = description != null && !description.isBlank();
        if (!hasPhoto && !hasDescription) {
            throw new InvalidEstimateRequestException("Add a photo or a description");
        }
        if (hasDescription && description.length() > MAX_DESCRIPTION) {
            throw new InvalidEstimateRequestException("Keep the description under " + MAX_DESCRIPTION + " characters");
        }

        List<Map<String, Object>> parts = new ArrayList<>();
        parts.add(Map.of("text", PROMPT));
        if (hasPhoto) {
            parts.add(Map.of("inlineData", Map.of(
                    "mimeType", PhotoValidator.mimeTypeOf(photo),
                    "data", Base64.getEncoder().encodeToString(photo))));
        }
        if (hasDescription) {
            parts.add(Map.of("text", "Description: " + description.strip()));
        }

        try {
            return parser.parse(gemini.generateJson(parts, SCHEMA));
        } catch (AiResponseException e) {
            log.warn("Asking again: {}", e.getMessage());
            return parser.parse(gemini.generateJson(parts, SCHEMA));
        }
    }
}
