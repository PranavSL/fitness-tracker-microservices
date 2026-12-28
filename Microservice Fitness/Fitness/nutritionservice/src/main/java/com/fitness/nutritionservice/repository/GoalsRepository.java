package com.fitness.nutritionservice.repository;

import com.fitness.nutritionservice.model.Goals;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface GoalsRepository extends MongoRepository<Goals, String> {
}
