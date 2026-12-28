package com.fitness.nutritionservice.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.List;

@Document(collection = "meals")
@CompoundIndex(def = "{'userId': 1, 'date': 1}")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Meal {
    @Id
    private String id;
    private String userId;
    /** ISO date as text: the user's calendar day, which must not shift with the server's time zone. */
    private String date;
    private MealType type;
    private List<FoodItem> foods;
    private Instant createdAt;
}
