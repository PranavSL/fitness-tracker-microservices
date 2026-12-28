package com.fitness.nutritionservice.exception;

/** There is neither a photo nor a description to estimate from. */
public class InvalidEstimateRequestException extends RuntimeException {
    public InvalidEstimateRequestException(String message) {
        super(message);
    }
}
