package com.fitness.nutritionservice.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

/** One workout. The activity id is the key, so an event that arrives twice counts once. */
@Document(collection = "burned_calories")
@CompoundIndex(def = "{'userId': 1, 'date': 1}")
public record BurnedCalories(@Id String activityId, String userId, String date, String type,
                             Integer duration, int kcal) {
}
