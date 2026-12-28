package com.fitness.activityservice.services;

import com.fitness.activityservice.ActivityRepository;
import com.fitness.activityservice.dto.ActivityRequest;
import com.fitness.activityservice.exception.UnknownUserException;
import com.fitness.activityservice.model.ActivityType;
import com.fitness.activityservice.model.Actvity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private ActivityRepository repository;
    @Mock
    private UserValidationService userValidationService;
    @Mock
    private KafkaTemplate<String, Actvity> kafkaTemplate;
    @InjectMocks
    private ActivityService service;

    private final ActivityRequest request = new ActivityRequest();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "topicName", "activity-events");
        request.setType(ActivityType.RUNNING);
        request.setDuration(30);
        request.setCaloriesBurned(300);
    }

    @Test
    void savesAndPublishesActivityForTheUser() {
        when(userValidationService.validateUser("alice")).thenReturn(true);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        assertThat(service.trackActivity("alice", request).getUserId()).isEqualTo("alice");

        verify(kafkaTemplate).send(eq("activity-events"), eq("alice"), any());
    }

    @Test
    void rejectsUnknownUserWithoutSaving() {
        when(userValidationService.validateUser("ghost")).thenReturn(false);

        assertThatThrownBy(() -> service.trackActivity("ghost", request)).isInstanceOf(UnknownUserException.class);

        verifyNoInteractions(repository, kafkaTemplate);
    }

    @Test
    void stillReturnsSavedActivityWhenKafkaIsDown() {
        when(userValidationService.validateUser("alice")).thenReturn(true);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(kafkaTemplate.send(any(), any(), any()))
                .thenThrow(new KafkaException("down"))
                .thenReturn(CompletableFuture.failedFuture(new KafkaException("down")));

        assertThat(service.trackActivity("alice", request)).isNotNull();
        assertThat(service.trackActivity("alice", request)).isNotNull();
    }
}
