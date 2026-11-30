package com.onlinerental.enums;

/** Rental lifecycle states; the API supports ACTIVE to RETURNED. */
public enum RentalStatus {
    /** The item is held by this rental. */
    ACTIVE,
    /** The return has been recorded. */
    RETURNED,
    /** Reserved for cancelled rentals. The API has no cancellation operation. */
    CANCELLED
}
