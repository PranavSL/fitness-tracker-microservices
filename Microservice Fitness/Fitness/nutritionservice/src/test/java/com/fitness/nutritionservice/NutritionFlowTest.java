package com.fitness.nutritionservice;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Runs the service with its real config against a real MongoDB. */
@Testcontainers(disabledWithoutDocker = true)
@AutoConfigureMockMvc
@SpringBootTest(properties = {
        "spring.config.additional-location=file:../configserver/src/main/resources/config/nutrition-service.yml",
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "GEMINI_URL=http://gemini.test",
        "GEMINI_KEY=test"
})
class NutritionFlowTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:7");

    @Autowired
    private MockMvc mvc;

    @Test
    void mealsBelongToOneUserAndOneDay() throws Exception {
        String created = mvc.perform(post("/api/meals").header("X-User-ID", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-28","type":"LUNCH","foods":[
                                 {"name":"Rice","grams":150,"kcal":195,"protein":4.1,"carbs":42,"fat":0.5},
                                 {"name":"Eggs","grams":120,"kcal":172,"protein":15.1,"carbs":0.8,"fat":11.9}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totals.kcal").value(367))
                .andExpect(jsonPath("$.totals.protein").value(19.2))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(created, "$.id");

        expectMeals("alice", "2026-12-28", 1);
        expectMeals("alice", "2026-12-27", 0);
        expectMeals("bob", "2026-12-28", 0);

        mvc.perform(delete("/api/meals/" + id).header("X-User-ID", "bob")).andExpect(status().isNotFound());
        expectMeals("alice", "2026-12-28", 1);
        mvc.perform(delete("/api/meals/" + id).header("X-User-ID", "alice")).andExpect(status().isNoContent());
        expectMeals("alice", "2026-12-28", 0);
    }

    private void expectMeals(String user, String date, int count) throws Exception {
        mvc.perform(get("/api/meals").param("date", date).header("X-User-ID", user))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(count));
    }
}
