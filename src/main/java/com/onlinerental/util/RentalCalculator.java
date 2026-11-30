package com.onlinerental.util;

import com.onlinerental.model.RentalPeriod;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Pure decimal rental calculations using an exclusive due date. */
public final class RentalCalculator {
    private RentalCalculator() { }

    /**
     * Multiplies the daily rate by the number of billable days.
     *
     * @param dailyRate nonnegative price with at most two decimal places
     * @param start inclusive starting date
     * @param due exclusive end date
     * @return price multiplied by the number of days
     * @throws IllegalArgumentException for invalid dates, rate, or an overflowing total
     */
    public static BigDecimal calculate(BigDecimal dailyRate, LocalDate start, LocalDate due) {
        validateDailyRate(dailyRate);
        new RentalPeriod(start, due);
        BigDecimal total = dailyRate.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(start, due)))
                .setScale(2, RoundingMode.UNNECESSARY);
        if (total.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Rental total exceeds maximum amount");
        }
        return total;
    }

    /**
     * Validates a nonnegative rate that fits a MySQL DECIMAL(10,2) column exactly.
     *
     * @param dailyRate candidate price
     * @throws IllegalArgumentException when absent, negative, too precise, or too large
     */
    public static void validateDailyRate(BigDecimal dailyRate) {
        if (dailyRate == null || dailyRate.signum() < 0 || dailyRate.scale() > 2
                || dailyRate.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("Invalid daily rate");
        }
    }
}
