package com.fitness.nutritionservice.service;

import com.fitness.nutritionservice.dto.DailySummary;
import com.fitness.nutritionservice.dto.GoalsResponse;
import com.fitness.nutritionservice.model.BurnedCalories;
import com.fitness.nutritionservice.model.Nutrients;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DailySummaryTest {

    private static final GoalsResponse GOALS = new GoalsResponse(2000, 100, false);

    private static BurnedCalories workout(String id, int kcal) {
        return new BurnedCalories(id, "alice", "2026-12-28", "RUNNING", 30, kcal);
    }

    @Test
    void workoutsRaiseTheBudget() {
        DailySummary day = DailySummary.of("2026-12-28", GOALS, new Nutrients(1500, 60.4, 150, 50), 2,
                List.of(workout("a", 300), workout("b", 150)));

        assertThat(day.burned()).isEqualTo(450);
        assertThat(day.remainingKcal()).isEqualTo(950);
        assertThat(day.remainingProtein()).isEqualTo(40);
    }

    @Test
    void budgetCanBeExceededButProteinLeftNeverGoesBelowZero() {
        DailySummary day = DailySummary.of("2026-12-28", GOALS, new Nutrients(2300, 130, 200, 90), 3, List.of());

        assertThat(day.remainingKcal()).isEqualTo(-300);
        assertThat(day.remainingProtein()).isZero();
    }
}
