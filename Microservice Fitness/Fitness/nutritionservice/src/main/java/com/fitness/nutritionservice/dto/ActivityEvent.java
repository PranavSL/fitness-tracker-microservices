package com.fitness.nutritionservice.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** The parts of an activity-events message that matter here. */
public record ActivityEvent(String id, String userId, String type, Integer duration, Integer caloriesBurned,
                            LocalDateTime startTime, LocalDateTime createdAt) {

    public boolean isUsable() {
        return id != null && userId != null && caloriesBurned != null && (startTime != null || createdAt != null);
    }

    public LocalDate date() {
        return (startTime != null ? startTime : createdAt).toLocalDate();
    }
}
