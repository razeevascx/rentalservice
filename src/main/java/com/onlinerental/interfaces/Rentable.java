package com.onlinerental.interfaces;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Capability to quote the cost of a rental period. */
public interface Rentable {
    /**
     * Quotes the charge for the half-open rental period.
     *
     * @param start inclusive first rental day
     * @param due exclusive end date, strictly after start
     * @return exact monetary charge
     * @throws IllegalArgumentException when the period is invalid
     */
    BigDecimal calculateRentalCost(LocalDate start, LocalDate due);
}
