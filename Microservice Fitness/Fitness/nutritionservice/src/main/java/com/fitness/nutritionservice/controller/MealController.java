package com.fitness.nutritionservice.controller;

import com.fitness.nutritionservice.dto.EstimateResponse;
import com.fitness.nutritionservice.dto.MealRequest;
import com.fitness.nutritionservice.dto.MealResponse;
import com.fitness.nutritionservice.service.MealEstimator;
import com.fitness.nutritionservice.service.MealService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/meals")
@RequiredArgsConstructor
public class MealController {

    private static final String USER_ID = "X-User-ID";

    private final MealService mealService;
    private final MealEstimator mealEstimator;

    @PostMapping(path = "/estimate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public EstimateResponse estimate(@RequestHeader(USER_ID) String userId,
                                     @RequestParam(required = false) MultipartFile photo,
                                     @RequestParam(required = false) String description) throws IOException {
        return new EstimateResponse(mealEstimator.estimate(photo == null ? null : photo.getBytes(), description));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MealResponse add(@RequestHeader(USER_ID) String userId, @Valid @RequestBody MealRequest request) {
        return mealService.add(userId, request);
    }

    @GetMapping
    public List<MealResponse> findByDate(@RequestHeader(USER_ID) String userId, @RequestParam LocalDate date) {
        return mealService.findByDate(userId, date);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(USER_ID) String userId, @PathVariable String id) {
        mealService.delete(userId, id);
    }
}
