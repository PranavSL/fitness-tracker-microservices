package com.fitness.aiservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.aiservice.exception.AiResponseException;
import com.fitness.aiservice.model.Actvity;
import com.fitness.aiservice.model.Recommendation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityAiService {
    private final GeminiService geminiService;

    public Recommendation generateRecommendation(Actvity actvity){
        String prompt = createPromptForActivity(actvity);
        String aiResponse = geminiService.getRecommendations(prompt);
        log.debug("Response from AI {}" , aiResponse);
        return processAIResponse(actvity,aiResponse);
    }

    private Recommendation processAIResponse(Actvity actvity, String aiResponse) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(aiResponse);
            JsonNode textNode = rootNode.path("candidates")
                    .path(0)
                    .path("content")
                    .path("parts")
                    .path(0)
                    .path("text");

            String jsonContent = textNode.asText()
                    .replaceAll("```json\\n","")
                    .replaceAll("\\n```","")
                    .trim();
            JsonNode analysisJson= mapper.readTree(jsonContent);
            JsonNode analysisNode = analysisJson.path("analysis");
            if (!analysisNode.isObject()) {
                throw new AiResponseException("AI response has no analysis", null);
            }
            StringBuilder fullAnalysis = new StringBuilder();
            addAnalysisSection(fullAnalysis,analysisNode,"overall","Overall:");
            addAnalysisSection(fullAnalysis,analysisNode,"pace","Pace:");
            addAnalysisSection(fullAnalysis,analysisNode,"heartRate","Heart Rate:");
            addAnalysisSection(fullAnalysis,analysisNode,"caloriesBurned","Calories :");

            List<String> improvements = extractImprovements(analysisJson.path("improvements"));
            List<String> suggestions = extractSuggestions(analysisJson.path("suggestions"));
            List<String> safety = extractSafetyGuidelines(analysisJson.path("safety"));


            return Recommendation.builder()
                    .id(actvity.getId()) // same id as the activity, so a redelivered message overwrites
                    .activityId(actvity.getId())
                    .userId(actvity.getUserId())
                    .type(String.valueOf(actvity.getType()))
                    .recommendation(fullAnalysis.toString().trim())
                    .suggestions(suggestions)
                    .safety(safety)
                    .improvements(improvements)
                    .createdAt(LocalDateTime.now())
                    .build();

        } catch (JsonProcessingException e) {
            throw new AiResponseException("AI response is not valid JSON", e);
        }

    }

    /** Shown when the AI service stays unavailable. */
    public Recommendation createDefaultRecommendation(Actvity actvity) {
        return Recommendation.builder()
                .id(actvity.getId())
                .activityId(actvity.getId())
                .userId(actvity.getUserId())
                .type(String.valueOf(actvity.getType()))
                .recommendation("Unable to generate detailed Analysis")
                .suggestions(Collections.singletonList("Continue with your current Routine"))
                .safety(Collections.singletonList("Consider consulting a fitness consultant"))
                .improvements(Arrays.asList(
                        "Always warm up before exercise",
                        "Stay hydrated",
                        "Listen to your body"
                ))
                .createdAt(LocalDateTime.now())
                .build();
    }

    private List<String> extractSuggestions(JsonNode suggestionsNode) {
        List<String> suggestions = new ArrayList<>();
        if(suggestionsNode.isArray())
        {
            suggestionsNode.forEach(suggestion->
                    {
                        String workout = suggestion.path("workout").asText();
                        String description = suggestion.path("description").asText();
                        suggestions.add(String.format("%s: %s",workout,description));
                    }
            );
        }
        return suggestions.isEmpty() ?
                Collections.singletonList("No specific suggestions provided") :
                suggestions;
    }

    private List<String> extractSafetyGuidelines(JsonNode safetyNode) {
        List<String> safetys = new ArrayList<>();
        if(safetyNode.isArray())
        {
            safetyNode.forEach(item ->safetys.add(item.asText()));


        }
        return safetys.isEmpty() ?
                Collections.singletonList("Follow general safety guidelines") :
                safetys;
    }

    private List<String> extractImprovements(JsonNode improvementsNode) {
        List<String> improvements = new ArrayList<>();
        if(improvementsNode.isArray())
        {
            improvementsNode.forEach(improvement->
                    {
                        String area = improvement.path("area").asText();
                        String detail = improvement.path("recommendation").asText();
                        improvements.add(String.format("%s: %s",area,detail));
                    }
                    );
        }
        return improvements.isEmpty() ?
                Collections.singletonList("No specific improvement provided") :
                improvements;
    }

    private void addAnalysisSection(StringBuilder fullAnalysis, JsonNode analysisNode, String key, String prefix) {
        if(!analysisNode.path(key).isMissingNode())
        {
            fullAnalysis.append(prefix)
                    .append(analysisNode.path(key).asText())
                    .append("\n\n");
        }
    }

    private String createPromptForActivity(Actvity actvity) {
        return String.format("""
        Analyze this fitness activity and provide detailed recommendations in the following EXACT JSON format:
        {
            "analysis": {
              "overall": "Overall analysis here",
              "pace": "Pace analysis here",
              "heartRate": "Heart rate analysis here",
              "caloriesBurned": "Calories analysis here"
            },
            "improvements": [         
              {
                "area": "Area name",
                "recommendation": "Detailed recommendation"
              }
            ],
            "suggestions": [
              {
                "workout": "Workout name",
                "description": "Detailed workout description"
              }
            ],
            "safety":[
              "Safety point 1",
              "Safety point 2"  
            ]
        }
        
        Analyze this activity:
        Activity Type: %s
        Duration: %d minutes
        Calories Burned: %d
        Additional Metrics: %s
        
        Provide detailed analysis focusing on performance, improvements, next workout suggestions, and safety guidelines.
        Ensure the response follows the EXACT JSON format shown above.  
        """,
                actvity.getType(),
                actvity.getDuration(),
                actvity.getCaloriesBurned(),
                actvity.getAdditionalMetrics()

        );
    }
}
