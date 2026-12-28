package com.fitness.nutritionservice.exception;

/** The photo is over the size limit. */
public class PhotoTooLargeException extends RuntimeException {
    public PhotoTooLargeException(String message) {
        super(message);
    }
}
