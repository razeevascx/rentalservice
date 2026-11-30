package com.onlinerental.exception;

/** The rental dates or calculated charge exceed the supported range. */
public class InvalidRentalRequestException extends RuntimeException {
    /**
     * Creates an exception with a safe client-facing message.
     *
     * @param message description of the failure
     */
    public InvalidRentalRequestException(String message) {
        super(message);
    }
}
