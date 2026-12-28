package com.fitness.nutritionservice.service;

import com.fitness.nutritionservice.dto.DailySummary;
import com.fitness.nutritionservice.dto.GoalsRequest;
import com.fitness.nutritionservice.dto.GoalsResponse;
import com.fitness.nutritionservice.model.Goals;
import com.fitness.nutritionservice.model.Meal;
import com.fitness.nutritionservice.model.Nutrients;
import com.fitness.nutritionservice.repository.BurnedCaloriesRepository;
import com.fitness.nutritionservice.repository.GoalsRepository;
import com.fitness.nutritionservice.repository.MealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DailyService {

    private static final GoalsResponse DEFAULT_GOALS = new GoalsResponse(2000, 75, true);

    private final MealRepository mealRepository;
    private final BurnedCaloriesRepository burnedCaloriesRepository;
    private final GoalsRepository goalsRepository;

    public DailySummary summary(String userId, LocalDate date) {
        String day = date.toString();
        List<Meal> meals = mealRepository.findByUserIdAndDateOrderByCreatedAt(userId, day);
        Nutrients eaten = Nutrients.sumOf(meals.stream().flatMap(meal -> meal.getFoods().stream()).toList());
        return DailySummary.of(day, goals(userId), eaten, meals.size(),
                burnedCaloriesRepository.findByUserIdAndDate(userId, day));
    }

    public GoalsResponse goals(String userId) {
        return goalsRepository.findById(userId)
                .map(goals -> new GoalsResponse(goals.kcal(), goals.protein(), false))
                .orElse(DEFAULT_GOALS);
    }

    public GoalsResponse setGoals(String userId, GoalsRequest request) {
        goalsRepository.save(new Goals(userId, request.kcal(), request.protein()));
        return goals(userId);
    }
}
