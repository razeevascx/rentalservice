package com.onlinerental.exception;

/** Another rental already holds the requested item. */
public class ItemAlreadyRentedException extends RuntimeException {
    /**
     * Creates an exception with a safe client-facing message.
     *
     * @param message description of the failure
     */
    public ItemAlreadyRentedException(String message) {
        super(message);
    }
}
