package com.onlinerental.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
/**
 * Input for an immediate reservation; cost and status are server controlled.
 *
 * @param userId renter identifier
 * @param itemId item identifier
 * @param startDate charge start
 * @param dueDate exclusive charge end
 */
public record RentalRequest(@NotNull @Positive Long userId, @NotNull @Positive Long itemId,
                            @NotNull LocalDate startDate, @NotNull LocalDate dueDate) {}
