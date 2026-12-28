package com.fitness.nutritionservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.nutritionservice.dto.DailySummary;
import com.fitness.nutritionservice.exception.AiResponseException;
import com.fitness.nutritionservice.exception.AiUnavailableException;
import com.fitness.nutritionservice.gemini.GeminiClient;
import com.fitness.nutritionservice.model.DailyTip;
import com.fitness.nutritionservice.repository.DailyTipRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Java decides what the numbers are, the AI only words the advice. A tip that mentions a number
 * we didn't give it is replaced by a simple rule-based one.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TipService {

    private static final int MAX_LENGTH = 300;
    private static final Pattern NUMBER = Pattern.compile("\\d+(?:[.,]\\d+)?");
    private static final Map<String, Object> SCHEMA = Map.of(
            "type", "OBJECT",
            "required", List.of("tip"),
            "properties", Map.of("tip", Map.of("type", "STRING")));

    private final GeminiClient gemini;
    private final DailyTipRepository repository;
    private final ObjectMapper mapper;

    /** Returns null when there is nothing to give a tip on. */
    public String tipFor(String userId, DailySummary day) {
        if (day.isEmpty()) {
            return null;
        }
        String facts = facts(day);
        String id = userId + ":" + day.date();
        return repository.findById(id)
                .filter(cached -> cached.basedOn().equals(facts))
                .map(DailyTip::text)
                .orElseGet(() -> createTip(id, facts, day));
    }

    private String createTip(String id, String facts, DailySummary day) {
        try {
            String answer = gemini.generateJson(List.of(Map.of("text", """
                    You are a friendly nutrition and training coach. Give one practical tip for the rest of this day,
                    in at most two short sentences, based on both food and training.
                    Suggest a concrete food or habit. Don't use any numbers except the ones below.
                    Never suggest skipping meals, eating very little, or exercising to make up for food.

                    """ + facts)), SCHEMA);
            String tip = mapper.readTree(answer).path("tip").asText().strip();
            if (isTrustworthy(tip, facts)) {
                repository.save(new DailyTip(id, facts, tip));
                return tip;
            }
            log.warn("Discarding a tip with made-up numbers or a bad length");
        } catch (AiUnavailableException | AiResponseException | JsonProcessingException e) {
            log.warn("No AI tip: {}", e.getMessage());
        }
        return ruleBasedTip(day);
    }

    static boolean isTrustworthy(String tip, String facts) {
        if (tip.isBlank() || tip.length() > MAX_LENGTH) {
            return false;
        }
        List<String> known = NUMBER.matcher(facts).results().map(result -> result.group()).toList();
        Matcher used = NUMBER.matcher(tip.replaceAll("(?<=\\d),(?=\\d{3})", "")); // 1,500 is 1500
        while (used.find()) {
            if (!known.contains(used.group())) {
                return false;
            }
        }
        return true;
    }

    static String ruleBasedTip(DailySummary day) {
        if (day.mealCount() == 0) {
            return "You've trained but not logged any food yet. Add your meals to see how the day adds up.";
        }
        if (day.remainingProtein() > 0) {
            return "You still have " + day.remainingProtein()
                    + " g of protein to go. Eggs, quark, beans or fish would help.";
        }
        return "You've reached your protein goal for today. Drink enough and get a good night's sleep.";
    }

    static String facts(DailySummary day) {
        StringBuilder facts = new StringBuilder("""
                Calorie goal: %d
                Calories eaten: %d
                Calories burned in workouts: %d
                Calories remaining: %d
                Protein goal: %d g
                Protein eaten: %d g
                Protein remaining: %d g
                """.formatted(day.goals().kcal(), day.eaten().kcal(), day.burned(), day.remainingKcal(),
                day.goals().protein(), Math.round(day.eaten().protein()), day.remainingProtein()));
        day.workouts().forEach(workout -> facts.append("Workout: ").append(workout.type())
                .append(", ").append(workout.duration()).append(" minutes\n"));
        return facts.toString();
    }
}
