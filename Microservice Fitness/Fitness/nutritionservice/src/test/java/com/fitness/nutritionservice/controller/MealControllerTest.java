package com.fitness.nutritionservice.controller;

import com.fitness.nutritionservice.exception.AiUnavailableException;
import com.fitness.nutritionservice.gemini.GeminiClient;
import com.fitness.nutritionservice.repository.MealRepository;
import com.fitness.nutritionservice.service.EstimateParser;
import com.fitness.nutritionservice.service.MealEstimator;
import com.fitness.nutritionservice.service.MealService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MealController.class, properties = "spring.cloud.config.enabled=false")
@Import({MealService.class, MealEstimator.class, EstimateParser.class})
class MealControllerTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0};
    private static final String RICE = """
            {"foods":[{"name":"Rice","grams":150,"kcal":195,"kcalMin":170,"kcalMax":220,
            "protein":4,"carbs":42,"fat":0.5,"alcohol":0}]}""";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private GeminiClient gemini;
    @MockitoBean
    private MealRepository repository;

    private ResultActions estimate(byte[] photo) throws Exception {
        return mvc.perform(multipart("/api/meals/estimate")
                .file(new MockMultipartFile("photo", "meal.jpg", "image/jpeg", photo))
                .header("X-User-ID", "alice"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void estimatesFromPhotoWithoutSaving() throws Exception {
        when(gemini.generateJson(any(), any())).thenReturn(RICE);

        estimate(JPEG).andExpect(status().isOk())
                .andExpect(jsonPath("$.foods[0].name").value("Rice"))
                .andExpect(jsonPath("$.foods[0].kcalMax").value(220));

        ArgumentCaptor<List<Map<String, Object>>> parts = ArgumentCaptor.forClass(List.class);
        verify(gemini).generateJson(parts.capture(), any());
        assertThat(parts.getValue().get(1).get("inlineData")).asString().contains("image/jpeg");
        verifyNoInteractions(repository);
    }

    @Test
    void estimatesFromDescriptionOnly() throws Exception {
        when(gemini.generateJson(any(), any())).thenReturn(RICE);

        mvc.perform(multipart("/api/meals/estimate").param("description", "150 g rice").header("X-User-ID", "alice"))
                .andExpect(status().isOk());
    }

    @Test
    void asksAgainOnceWhenTheAnswerIsImplausible() throws Exception {
        when(gemini.generateJson(any(), any())).thenReturn("nonsense").thenReturn(RICE);
        estimate(JPEG).andExpect(status().isOk());

        when(gemini.generateJson(any(), any())).thenReturn("nonsense");
        estimate(JPEG).andExpect(status().isBadGateway());
        verify(gemini, times(4)).generateJson(any(), any());
    }

    @Test
    void reportsUnavailableAi() throws Exception {
        when(gemini.generateJson(any(), any())).thenThrow(new AiUnavailableException("down", null));

        estimate(JPEG).andExpect(status().isServiceUnavailable());
    }

    @Test
    void rejectsBadUploadsBeforeCallingTheAi() throws Exception {
        estimate("<script>alert(1)</script>".getBytes()).andExpect(status().isUnsupportedMediaType());
        estimate(Arrays.copyOf(JPEG, 5 * 1024 * 1024 + 1)).andExpect(status().isPayloadTooLarge());
        mvc.perform(multipart("/api/meals/estimate").header("X-User-ID", "alice")).andExpect(status().isBadRequest());

        verifyNoInteractions(gemini);
    }

    @Test
    void rejectsInvalidMeal() throws Exception {
        mvc.perform(post("/api/meals").header("X-User-ID", "alice").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-28","type":"LUNCH","foods":[{"name":"","grams":-5}]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors['foods[0].name']").exists())
                .andExpect(jsonPath("$.errors['foods[0].grams']").exists())
                .andExpect(jsonPath("$.errors['foods[0].kcal']").exists());

        verifyNoInteractions(repository);
    }
}
