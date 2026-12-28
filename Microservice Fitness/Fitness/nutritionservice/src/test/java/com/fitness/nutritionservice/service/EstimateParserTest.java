package com.fitness.nutritionservice.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.nutritionservice.exception.AiResponseException;
import com.fitness.nutritionservice.model.FoodItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EstimateParserTest {

    private final EstimateParser parser = new EstimateParser(
            new ObjectMapper().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES));

    private static String food(double grams, double kcal, double min, double max,
                               double protein, double carbs, double fat, double alcohol) {
        return """
                {"foods":[{"name":" Food ","grams":%s,"kcal":%s,"kcalMin":%s,"kcalMax":%s,
                "protein":%s,"carbs":%s,"fat":%s,"alcohol":%s}]}"""
                .formatted(grams, kcal, min, max, protein, carbs, fat, alcohol);
    }

    @Test
    void readsPlausibleFood() {
        assertThat(parser.parse(food(150, 195.4, 170, 220, 4.04, 42, 0.5, 0)))
                .containsExactly(new FoodItem("Food", 150, 195, 170, 220, 4.0, 42.0, 0.5));
    }

    @Test
    void noFoodIsAValidAnswer() {
        assertThat(parser.parse("{\"foods\":[]}")).isEmpty();
    }

    @Test
    void acceptsBeerBecauseAlcoholHasCalories() {
        assertThat(parser.parse(food(500, 215, 200, 230, 2.5, 18, 0, 19.5))).hasSize(1);
    }

    @ParameterizedTest(name = "{8}")
    @CsvSource({
            "150, -10,   0,  20,  4,  42, 1, 0, negative calories",
            "150, 195, 170, 220, -4,  42, 1, 0, negative macro",
            "0,     0,   0,   0,  0,   0, 0, 0, no weight",
            "100, 900, 800, 950,  5,  10, 2, 0, calories far above macros",
            "100, 100,  90, 110, 60,  60, 5, 0, more nutrients than food",
            "150, 195, 200, 220,  4,  42, 1, 0, calories below their range",
            "9000, 0,    0,   0,  0,   0, 0, 0, absurd portion"
    })
    void rejectsImplausibleNumbers(double grams, double kcal, double min, double max,
                                   double protein, double carbs, double fat, double alcohol, String reason) {
        String answer = food(grams, kcal, min, max, protein, carbs, fat, alcohol);

        assertThatThrownBy(() -> parser.parse(answer)).as(reason).isInstanceOf(AiResponseException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"not json", "{}", "null", "{\"foods\":[{\"name\":\"Rice\"}]}", "{\"foods\":[null]}"})
    void rejectsUnusableAnswers(String answer) {
        assertThatThrownBy(() -> parser.parse(answer)).isInstanceOf(AiResponseException.class);
    }
}
