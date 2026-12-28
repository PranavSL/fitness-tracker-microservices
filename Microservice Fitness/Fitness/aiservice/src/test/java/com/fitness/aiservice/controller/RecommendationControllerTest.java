package com.fitness.aiservice.controller;

import com.fitness.aiservice.model.Recommendation;
import com.fitness.aiservice.repository.RecommendationRepository;
import com.fitness.aiservice.service.RecommendationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RecommendationController.class, properties = "spring.cloud.config.enabled=false")
@Import(RecommendationService.class)
class RecommendationControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RecommendationRepository repository;

    @Test
    void onlyTheOwnerCanReadARecommendation() throws Exception {
        when(repository.findByActivityIdAndUserId("a1", "alice"))
                .thenReturn(Optional.of(Recommendation.builder().activityId("a1").build()));

        mvc.perform(get("/api/recommendations/activity/a1").header("X-User-ID", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activityId").value("a1"));
        mvc.perform(get("/api/recommendations/activity/a1").header("X-User-ID", "bob"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/recommendations/activity/a1"))
                .andExpect(status().isBadRequest());
    }
}
