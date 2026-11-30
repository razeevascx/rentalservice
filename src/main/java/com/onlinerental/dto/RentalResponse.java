package com.onlinerental.dto;

import com.onlinerental.model.Rental;
import com.onlinerental.enums.RentalStatus;
import java.math.BigDecimal;
import java.time.*;
/**
 * Rental representation.
 *
 * @param id identifier
 * @param userId renter
 * @param itemId item
 * @param startDate start
 * @param dueDate exclusive end
 * @param returnedAt actual return time
 * @param status rental state
 * @param totalCost agreed charge
 */
public record RentalResponse(Long id, Long userId, Long itemId, LocalDate startDate, LocalDate dueDate,
                             LocalDateTime returnedAt, RentalStatus status, BigDecimal totalCost) {
    /**
     * Maps a domain rental.
     *
     * @param rental source
     * @return response
     */
    public static RentalResponse from(Rental rental) {
        return new RentalResponse(rental.getId(), rental.getUserId(), rental.getItemId(), rental.getStartDate(), rental.getDueDate(), rental.getReturnedAt(), rental.getStatus(), rental.getTotalCost());
    }
}
