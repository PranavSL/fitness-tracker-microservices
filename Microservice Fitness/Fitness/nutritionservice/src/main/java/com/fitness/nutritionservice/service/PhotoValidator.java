package com.fitness.nutritionservice.service;

import com.fitness.nutritionservice.exception.PhotoTooLargeException;
import com.fitness.nutritionservice.exception.UnsupportedPhotoException;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;

/** Checks size and real file type. The file name and content type sent by a client prove nothing. */
final class PhotoValidator {

    static final int MAX_BYTES = 5 * 1024 * 1024;

    private PhotoValidator() {
    }

    static String mimeTypeOf(byte[] photo) {
        if (photo.length > MAX_BYTES) {
            throw new PhotoTooLargeException("The photo is larger than 5 MB");
        }
        String start = HexFormat.of().formatHex(photo, 0, Math.min(photo.length, 8));
        if (start.startsWith("ffd8ff")) {
            return "image/jpeg";
        }
        if (start.equals("89504e470d0a1a0a")) {
            return "image/png";
        }
        if (photo.length >= 12 && "RIFF".equals(ascii(photo, 0)) && "WEBP".equals(ascii(photo, 8))) {
            return "image/webp";
        }
        throw new UnsupportedPhotoException("Use a JPEG, PNG or WebP photo");
    }

    private static String ascii(byte[] bytes, int from) {
        return new String(Arrays.copyOfRange(bytes, from, from + 4), StandardCharsets.US_ASCII);
    }
}
