package com.fitness.nutritionservice.exception;

/** The file is not a JPEG, PNG or WebP image. */
public class UnsupportedPhotoException extends RuntimeException {
    public UnsupportedPhotoException(String message) {
        super(message);
    }
}
