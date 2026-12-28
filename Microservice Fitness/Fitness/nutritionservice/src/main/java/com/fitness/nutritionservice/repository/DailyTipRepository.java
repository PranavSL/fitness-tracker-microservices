package com.fitness.nutritionservice.repository;

import com.fitness.nutritionservice.model.DailyTip;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DailyTipRepository extends MongoRepository<DailyTip, String> {
}
