package com.fitness.activityservice.controller;

import com.fitness.activityservice.dto.ActivityResponse;
import com.fitness.activityservice.exception.UnknownUserException;
import com.fitness.activityservice.exception.UserServiceUnavailableException;
import com.fitness.activityservice.services.ActivityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ActivityController.class, properties = "spring.cloud.config.enabled=false")
class ActivityControllerTest {

    private static final String VALID = "{\"type\":\"RUNNING\",\"duration\":30,\"caloriesBurned\":300,\"userId\":\"bob\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ActivityService activityService;

    private ResultActions postAsAlice(String body) throws Exception {
        return mvc.perform(post("/api/activities").header("X-User-ID", "alice")
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void tracksActivityForTheCallerNotTheBody() throws Exception {
        when(activityService.trackActivity(any(), any())).thenReturn(new ActivityResponse());

        postAsAlice(VALID).andExpect(status().isOk());

        verify(activityService).trackActivity(eq("alice"), any());
    }

    @Test
    void reportsEveryInvalidField() throws Exception {
        postAsAlice("{\"duration\":0,\"caloriesBurned\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.type").exists())
                .andExpect(jsonPath("$.errors.duration").exists())
                .andExpect(jsonPath("$.errors.caloriesBurned").exists());

        verifyNoInteractions(activityService);
    }

    @Test
    void rejectsUnknownActivityType() throws Exception {
        postAsAlice("{\"type\":\"NAPPING\",\"duration\":30,\"caloriesBurned\":1}").andExpect(status().isBadRequest());
    }

    @Test
    void mapsServiceErrorsToStatusCodes() throws Exception {
        when(activityService.trackActivity(any(), any()))
                .thenThrow(new UnknownUserException("Unknown user"))
                .thenThrow(new UserServiceUnavailableException("User service is unavailable", null));

        postAsAlice(VALID).andExpect(status().isForbidden());
        postAsAlice(VALID).andExpect(status().isServiceUnavailable());
    }
}
