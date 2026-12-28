package com.fitness.aiservice.service;

import com.fitness.aiservice.exception.RecommendationNotFoundException;
import com.fitness.aiservice.model.Recommendation;
import com.fitness.aiservice.repository.RecommendationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationService {
    private final RecommendationRepository recommendationRepository;

    public List<Recommendation> getUserRecommendation(String userId) {
        return recommendationRepository.findByUserId(userId);
    }

    public Recommendation getActivityRecommendation(String activityId, String userId) {
        return recommendationRepository.findByActivityIdAndUserId(activityId, userId)
                .orElseThrow(() -> new RecommendationNotFoundException("No recommendation for activity " + activityId));
    }
}
