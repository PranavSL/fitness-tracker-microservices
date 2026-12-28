package com.fitness.nutritionservice.exception;

/** Gemini answered, but the answer can't be trusted. */
public class AiResponseException extends RuntimeException {
    public AiResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
