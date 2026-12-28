package com.fitness.nutritionservice.repository;

import com.fitness.nutritionservice.model.Meal;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface MealRepository extends MongoRepository<Meal, String> {
    List<Meal> findByUserIdAndDateOrderByCreatedAt(String userId, String date);

    long deleteByIdAndUserId(String id, String userId);
}
