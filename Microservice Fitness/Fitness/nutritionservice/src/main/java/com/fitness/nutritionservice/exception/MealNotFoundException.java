package com.fitness.nutritionservice.exception;

/** The meal doesn't exist or belongs to someone else. */
public class MealNotFoundException extends RuntimeException {
    public MealNotFoundException(String message) {
        super(message);
    }
}
