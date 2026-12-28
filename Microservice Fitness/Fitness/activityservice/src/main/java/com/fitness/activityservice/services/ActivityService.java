package com.fitness.activityservice.services;

import com.fitness.activityservice.ActivityRepository;
import com.fitness.activityservice.dto.ActivityRequest;
import com.fitness.activityservice.dto.ActivityResponse;
import com.fitness.activityservice.exception.UnknownUserException;
import com.fitness.activityservice.model.Actvity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserValidationService userValidationService;
    private final KafkaTemplate<String,Actvity> kafkaTemplate;

    @Value("${kafka.topic.name}")
    private String topicName;

    public ActivityResponse trackActivity(String userId, ActivityRequest activityRequest) {


        if (!userValidationService.validateUser(userId)) {
            throw new UnknownUserException("Unknown user");
        }
        Actvity actvity = Actvity.builder()
                .userId(userId)
                .type(activityRequest.getType())
                .caloriesBurned(activityRequest.getCaloriesBurned())
                .startTime(activityRequest.getStartTime())
                .additionalMetrics(activityRequest.getAdditionalMetrics())
                .duration(activityRequest.getDuration())
                .build();



        Actvity savedActivity = activityRepository.save(actvity);

        publish(savedActivity);
        return mapToResponse(savedActivity);
    }

    /** The activity is already saved, so a Kafka problem is logged and must not fail the request. */
    private void publish(Actvity activity) {
        try {
            kafkaTemplate.send(topicName, activity.getUserId(), activity)
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Could not publish activity {}", activity.getId(), ex);
                        }
                    });
        } catch (KafkaException e) {
            log.error("Could not publish activity {}", activity.getId(), e);
        }
    }

    private ActivityResponse mapToResponse(Actvity savedActivity) {
        ActivityResponse activityResponse = new ActivityResponse();
        activityResponse.setId(savedActivity.getId());
        activityResponse.setType(savedActivity.getType());
        activityResponse.setUserId(savedActivity.getUserId());
        activityResponse.setDuration(savedActivity.getDuration());
        activityResponse.setCaloriesBurned(savedActivity.getCaloriesBurned());
        activityResponse.setStartTime(savedActivity.getStartTime());
        activityResponse.setAdditionalMetrics(savedActivity.getAdditionalMetrics());
        activityResponse.setCreatedAt(savedActivity.getCreatedAt());
        activityResponse.setUpdatedAt(savedActivity.getUpdatedAt());

        return activityResponse;
    }

    public List<ActivityResponse> getUserActivities(String userId) {
        List<Actvity> actvityList=  activityRepository.findByUserId(userId);
        return actvityList.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }
}
