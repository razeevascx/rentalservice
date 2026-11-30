package com.onlinerental.model;

import java.time.LocalDate;

/**
 * Owned immutable date range composed into a rental; due date is exclusive.
 *
 * @param startDate inclusive start
 * @param dueDate exclusive end
 */
public record RentalPeriod(LocalDate startDate, LocalDate dueDate) {
    /**
     * Validates a strictly increasing range supported by MySQL DATE columns.
     *
     * @param startDate first billable day
     * @param dueDate first day outside the billing period
     * @throws IllegalArgumentException when dates are absent, reversed, or outside years 1000–9999
     */
    public RentalPeriod {
        if (startDate == null || dueDate == null || !dueDate.isAfter(startDate)) {
            throw new IllegalArgumentException("Due date must be after start date");
        }
        if (startDate.getYear() < 1000 || dueDate.getYear() > 9999) {
            throw new IllegalArgumentException("Rental dates must be within years 1000 to 9999");
        }
    }
}
