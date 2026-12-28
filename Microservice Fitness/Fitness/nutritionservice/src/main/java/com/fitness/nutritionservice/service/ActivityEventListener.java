package com.fitness.nutritionservice.service;

import com.fitness.nutritionservice.dto.ActivityEvent;
import com.fitness.nutritionservice.model.BurnedCalories;
import com.fitness.nutritionservice.repository.BurnedCaloriesRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Keeps its own copy of the calories burned, so the daily view doesn't depend on the activity service. */
@Component
@RequiredArgsConstructor
@Slf4j
public class ActivityEventListener {

    private final BurnedCaloriesRepository repository;

    @KafkaListener(topics = "${kafka.topic.name}")
    public void onActivity(ActivityEvent event) {
        if (!event.isUsable()) {
            log.warn("Ignoring incomplete activity {}", event.id());
            return;
        }
        repository.save(new BurnedCalories(event.id(), event.userId(), event.date().toString(),
                event.type(), event.duration(), event.caloriesBurned()));
    }
}
