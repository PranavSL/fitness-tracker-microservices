package com.fitness.nutritionservice.exception;

/** Gemini didn't answer or refused the request. */
public class AiUnavailableException extends RuntimeException {
    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
