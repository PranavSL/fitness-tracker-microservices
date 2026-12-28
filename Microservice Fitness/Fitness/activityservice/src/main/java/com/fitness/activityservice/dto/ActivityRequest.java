package com.fitness.activityservice.dto;

import com.fitness.activityservice.model.ActivityType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
public class ActivityRequest {
    @NotNull(message = "Activity type is required")
    private ActivityType type;

    /** Minutes. */
    @NotNull(message = "Duration is required")
    @Min(value = 1, message = "Duration must be at least 1 minute")
    @Max(value = 1440, message = "Duration can't exceed 24 hours")
    private Integer duration;

    @NotNull(message = "Calories burned is required")
    @Min(value = 0, message = "Calories burned can't be negative")
    @Max(value = 20000, message = "Calories burned can't exceed 20000")
    private Integer caloriesBurned;

    private LocalDateTime startTime;

    @Size(max = 20, message = "At most 20 additional metrics are allowed")
    private Map<String, Object> additionalMetrics;
}
