package com.fitness.nutritionservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.nutritionservice.dto.DailySummary;
import com.fitness.nutritionservice.dto.GoalsResponse;
import com.fitness.nutritionservice.exception.AiUnavailableException;
import com.fitness.nutritionservice.gemini.GeminiClient;
import com.fitness.nutritionservice.model.DailyTip;
import com.fitness.nutritionservice.model.Nutrients;
import com.fitness.nutritionservice.repository.DailyTipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TipServiceTest {

    @Mock
    private GeminiClient gemini;
    @Mock
    private DailyTipRepository repository;

    private static DailySummary day(int kcal, double protein, int meals) {
        return DailySummary.of("2026-12-28", new GoalsResponse(2000, 100, false),
                new Nutrients(kcal, protein, 0, 0), meals, List.of());
    }

    private String tipFor(DailySummary day) {
        return new TipService(gemini, repository, new ObjectMapper()).tipFor("alice", day);
    }

    @Test
    void savesTipThatOnlyUsesGivenNumbers() {
        when(gemini.generateJson(any(), any())).thenReturn("{\"tip\":\"You have 40 g of protein left, try quark.\"}");

        assertThat(tipFor(day(1500, 60, 2))).isEqualTo("You have 40 g of protein left, try quark.");
        verify(repository).save(any());
    }

    @Test
    void understandsThousandsSeparators() {
        String facts = TipService.facts(day(1500, 60, 2));

        assertThat(TipService.isTrustworthy("You've had 1,500 kcal.", facts)).isTrue();
        assertThat(TipService.isTrustworthy("You've had 1,700 kcal.", facts)).isFalse();
    }

    @Test
    void replacesTipWithInventedNumbers() {
        when(gemini.generateJson(any(), any())).thenReturn("{\"tip\":\"Eat 55 g of protein.\"}");

        assertThat(tipFor(day(1500, 60, 2))).contains("40 g of protein to go");
        verify(repository, never()).save(any());
    }

    @Test
    void fallsBackToARuleWhenTheAiIsDown() {
        when(gemini.generateJson(any(), any())).thenThrow(new AiUnavailableException("down", null));

        assertThat(tipFor(day(1500, 120, 2))).contains("reached your protein goal");
    }

    @Test
    void reusesTipUntilTheNumbersChange() {
        DailySummary day = day(1500, 60, 2);
        when(repository.findById("alice:2026-12-28"))
                .thenReturn(Optional.of(new DailyTip("alice:2026-12-28", TipService.facts(day), "cached")));
        assertThat(tipFor(day)).isEqualTo("cached");
        verifyNoInteractions(gemini);

        when(gemini.generateJson(any(), any())).thenReturn("{\"tip\":\"new\"}");
        assertThat(tipFor(day(1600, 60, 2))).isEqualTo("new");
    }

    @Test
    void saysNothingAboutAnEmptyDay() {
        assertThat(tipFor(day(0, 0, 0))).isNull();
        verifyNoInteractions(gemini);
    }
}
