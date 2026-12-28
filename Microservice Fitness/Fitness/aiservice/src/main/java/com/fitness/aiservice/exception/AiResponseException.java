package com.fitness.aiservice.exception;

/** Gemini answered, but not with the JSON we asked for. */
public class AiResponseException extends RuntimeException {
    public AiResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
