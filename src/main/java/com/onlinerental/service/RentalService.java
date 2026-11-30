package com.onlinerental.service;

import com.onlinerental.dao.*;
import com.onlinerental.dto.RentalRequest;
import com.onlinerental.enums.RentalStatus;
import com.onlinerental.exception.*;
import com.onlinerental.model.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
/** Maintains atomic item-availability and rental-state transitions. */
@Service
public class RentalService {
    private final UserDAO users;
    private final ItemDAO items;
    private final RentalDAO rentals;
    /**
     * Creates the rental service.
     *
     * @param users user gateway
     * @param items item gateway
     * @param rentals rental gateway
     */
    public RentalService(UserDAO users, ItemDAO items, RentalDAO rentals) {
        this.users = users;
        this.items = items;
        this.rentals = rentals;
    }
    /**
     * Lists rental records in ascending database ID order.
     *
     * @return rentals
     */
    public List<Rental> findAll() {
        return rentals.findAll();
    }
    /**
     * Looks up a single rental by its database ID.
     *
     * @param id identifier
     * @return rental
     * @throws RecordNotFoundException when absent
     */
    public Rental findById(Long id) {
        return rentals.findById(id).orElseThrow(() -> new RecordNotFoundException("Rental not found"));
    }
    /**
     * Claims an available item and records its agreed charge atomically.
     *
     * @param request renter, item and dates
     * @return saved rental
     * @throws InvalidRentalRequestException for invalid dates or excessive cost
     * @throws ItemAlreadyRentedException when another rental owns the item
     * @throws RecordNotFoundException if the user or item does not exist
     */
    @Transactional
    public Rental create(RentalRequest request) {
        if (request.startDate() == null || request.dueDate() == null || !request.dueDate().isAfter(request.startDate()))
            throw new InvalidRentalRequestException("dueDate must be after startDate");
        if (request.startDate().getYear() < 1000 || request.dueDate().getYear() > 9999) {
            throw new InvalidRentalRequestException("Rental dates must be within years 1000 through 9999");
        }
        users.findById(request.userId()).orElseThrow(() -> new RecordNotFoundException("User not found"));
        items.findById(request.itemId()).orElseThrow(() -> new RecordNotFoundException("Item not found"));
        if (!items.claimAvailable(request.itemId())) throw new ItemAlreadyRentedException("Item is unavailable");
        Item item = items.findByIdForUpdate(request.itemId()).orElseThrow(() -> new RecordNotFoundException("Item not found"));
        BigDecimal cost = item.calculateRentalCost(request.startDate(), request.dueDate());
        if (cost.compareTo(new BigDecimal("99999999.99")) > 0) throw new InvalidRentalRequestException("Total cost exceeds supported amount");
        return rentals.create(new Rental(null, request.userId(), request.itemId(), request.startDate(), request.dueDate(), null, RentalStatus.ACTIVE, cost));
    }
    /**
     * Returns an active rental exactly once, releasing its item in the same transaction.
     *
     * @param id rental identifier
     * @return returned rental
     * @throws RentalNotActiveException when already returned
     */
    @Transactional
    public Rental returnRental(Long id) {
        Rental rental = findById(id);
        if (!rentals.markReturned(id)) throw new RentalNotActiveException("Rental is not active");
        items.release(rental.getItemId());
        return findById(id);
    }
}
