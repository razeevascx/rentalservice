package com.onlinerental.exception;

/** A return was requested for a rental that is no longer active. */
public class RentalNotActiveException extends RuntimeException {
    /**
     * Creates an exception with a safe client-facing message.
     *
     * @param message description of the failure
     */
    public RentalNotActiveException(String message) {
        super(message);
    }
}
