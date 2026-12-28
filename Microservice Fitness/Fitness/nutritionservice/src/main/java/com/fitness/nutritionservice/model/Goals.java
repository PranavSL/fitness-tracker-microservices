package com.fitness.nutritionservice.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "goals")
public record Goals(@Id String userId, int kcal, int protein) {
}
