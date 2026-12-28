package com.fitness.nutritionservice.repository;

import com.fitness.nutritionservice.model.BurnedCalories;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface BurnedCaloriesRepository extends MongoRepository<BurnedCalories, String> {
    List<BurnedCalories> findByUserIdAndDate(String userId, String date);
}
