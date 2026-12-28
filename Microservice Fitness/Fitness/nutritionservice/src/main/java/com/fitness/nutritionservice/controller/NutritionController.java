package com.fitness.nutritionservice.controller;

import com.fitness.nutritionservice.dto.DailySummary;
import com.fitness.nutritionservice.dto.GoalsRequest;
import com.fitness.nutritionservice.dto.GoalsResponse;
import com.fitness.nutritionservice.dto.TipResponse;
import com.fitness.nutritionservice.service.DailyService;
import com.fitness.nutritionservice.service.TipService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/nutrition")
@RequiredArgsConstructor
public class NutritionController {

    private static final String USER_ID = "X-User-ID";

    private final DailyService dailyService;
    private final TipService tipService;

    @GetMapping("/goals")
    public GoalsResponse goals(@RequestHeader(USER_ID) String userId) {
        return dailyService.goals(userId);
    }

    @PutMapping("/goals")
    public GoalsResponse setGoals(@RequestHeader(USER_ID) String userId, @Valid @RequestBody GoalsRequest request) {
        return dailyService.setGoals(userId, request);
    }

    @GetMapping("/daily")
    public DailySummary daily(@RequestHeader(USER_ID) String userId, @RequestParam LocalDate date) {
        return dailyService.summary(userId, date);
    }

    /** Separate from the summary, because the numbers shouldn't wait for the AI. */
    @GetMapping("/daily/tip")
    public TipResponse tip(@RequestHeader(USER_ID) String userId, @RequestParam LocalDate date) {
        return new TipResponse(tipService.tipFor(userId, dailyService.summary(userId, date)));
    }
}
