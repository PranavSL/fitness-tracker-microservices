package com.fitness.nutritionservice.dto;

import com.fitness.nutritionservice.model.BurnedCalories;
import com.fitness.nutritionservice.model.Nutrients;

import java.util.List;

public record DailySummary(String date, GoalsResponse goals, Nutrients eaten, int burned,
                           int remainingKcal, int remainingProtein, int mealCount, List<Workout> workouts) {

    public record Workout(String activityId, String type, Integer duration, int kcal) {
    }

    /** Workouts raise the day's budget. A negative remainingKcal means the budget is exceeded. */
    public static DailySummary of(String date, GoalsResponse goals, Nutrients eaten, int mealCount,
                                  List<BurnedCalories> activities) {
        int burned = activities.stream().mapToInt(BurnedCalories::kcal).sum();
        return new DailySummary(date, goals, eaten, burned,
                goals.kcal() + burned - eaten.kcal(),
                (int) Math.max(0, Math.round(goals.protein() - eaten.protein())),
                mealCount,
                activities.stream()
                        .map(a -> new Workout(a.activityId(), a.type(), a.duration(), a.kcal()))
                        .toList());
    }

    public boolean isEmpty() {
        return mealCount == 0 && workouts.isEmpty();
    }
}
