package com.fitness.nutritionservice.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** Cached tip. It is only valid while the day still has the numbers it was written for. */
@Document(collection = "daily_tips")
public record DailyTip(@Id String id, String basedOn, String text) {
}
