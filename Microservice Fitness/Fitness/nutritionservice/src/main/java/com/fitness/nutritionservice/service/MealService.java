package com.fitness.nutritionservice.service;

import com.fitness.nutritionservice.dto.MealRequest;
import com.fitness.nutritionservice.dto.MealResponse;
import com.fitness.nutritionservice.exception.MealNotFoundException;
import com.fitness.nutritionservice.model.Meal;
import com.fitness.nutritionservice.repository.MealRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MealService {

    private final MealRepository mealRepository;

    public MealResponse add(String userId, MealRequest request) {
        return MealResponse.from(mealRepository.save(Meal.builder()
                .userId(userId)
                .date(request.date().toString())
                .type(request.type())
                .foods(request.foods())
                .createdAt(Instant.now())
                .build()));
    }

    public List<MealResponse> findByDate(String userId, LocalDate date) {
        return mealRepository.findByUserIdAndDateOrderByCreatedAt(userId, date.toString()).stream()
                .map(MealResponse::from)
                .toList();
    }

    public void delete(String userId, String mealId) {
        if (mealRepository.deleteByIdAndUserId(mealId, userId) == 0) {
            throw new MealNotFoundException("Meal not found");
        }
    }
}
