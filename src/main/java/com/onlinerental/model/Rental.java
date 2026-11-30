package com.onlinerental.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import com.onlinerental.enums.RentalStatus;

/** Immutable rental domain state with constructor validation. */
public final class Rental extends BaseEntity {
    private final Long userId;
    private final Long itemId;
    private final LocalDateTime returnedAt;
    private final RentalStatus status;
    private final BigDecimal totalCost;
    private final RentalPeriod period;

    /**
     * Creates the rental snapshot from its stored fields.
     *
     * @param id database identity, or null for a new entity
     * @param userId identity of the renter
     * @param itemId identity of the rented item
     * @param startDate first billable day
     * @param dueDate exclusive end of the billing period
     * @param returnedAt recorded time of return, or null before return
     * @param status recorded rental lifecycle state
     * @param totalCost agreed charge for the entire period
     * @throws IllegalArgumentException if a value violates domain constraints
     */
    public Rental(Long id, Long userId, Long itemId, LocalDate startDate, LocalDate dueDate, LocalDateTime returnedAt, RentalStatus status, BigDecimal totalCost) {
        super(id);
        if (userId == null || userId <= 0 || itemId == null || itemId <= 0) throw new IllegalArgumentException("User and item ids must be positive");
        if (status == null || (status == RentalStatus.RETURNED) != (returnedAt != null)) throw new IllegalArgumentException("Invalid rental state");
        if (totalCost == null || totalCost.signum() < 0 || totalCost.scale() > 2 || totalCost.compareTo(new BigDecimal("99999999.99")) > 0) throw new IllegalArgumentException("Invalid total cost");
        this.period = new RentalPeriod(startDate, dueDate);
        this.userId = userId;
        this.itemId = itemId;
        this.returnedAt = returnedAt;
        this.status = status;
        this.totalCost = totalCost;
    }

    /** {@return identity of the renter} */
    public Long getUserId() { return userId; }

    /** {@return identity of the rented item} */
    public Long getItemId() { return itemId; }

    /** {@return first billable day} */
    public LocalDate getStartDate() { return period.startDate(); }

    /** {@return exclusive end of the billing period} */
    public LocalDate getDueDate() { return period.dueDate(); }

    /** {@return recorded time of return, or null before return} */
    public LocalDateTime getReturnedAt() { return returnedAt; }

    /** {@return recorded rental lifecycle state} */
    public RentalStatus getStatus() { return status; }

    /** {@return agreed charge for the entire period} */
    public BigDecimal getTotalCost() { return totalCost; }

    /** {@return owned immutable period} */
    public RentalPeriod getPeriod() { return period; }
}
