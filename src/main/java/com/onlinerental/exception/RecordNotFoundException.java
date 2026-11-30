package com.onlinerental.exception;

/** A requested user, item, or rental has no matching database row. */
public class RecordNotFoundException extends RuntimeException {
    /**
     * Creates an exception with a safe client-facing message.
     *
     * @param message description of the failure
     */
    public RecordNotFoundException(String message) {
        super(message);
    }
}
