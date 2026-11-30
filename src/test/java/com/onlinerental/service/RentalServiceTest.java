package com.onlinerental.service;

import com.onlinerental.dao.*;
import com.onlinerental.dto.RentalRequest;
import com.onlinerental.enums.*;
import com.onlinerental.exception.*;
import com.onlinerental.model.*;
import org.junit.jupiter.api.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RentalServiceTest {
    private final UserDAO users=mock(UserDAO.class);
    private final ItemDAO items=mock(ItemDAO.class);
    private final RentalDAO rentals=mock(RentalDAO.class);
    private final RentalService service=new RentalService(users,items,rentals);
    private final LocalDate start=LocalDate.of(2026,11,20);
    private final Item item=new Item(2L,"Clean Code","Book",ItemCategory.BOOK,new BigDecimal("2.50"),true);
    private final User user=new User(1L,"Alice","alice@example.com",LocalDateTime.now());
    private RentalRequest request() { return new RentalRequest(1L,2L,start,start.plusDays(3)); }
    private void found() {
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(items.findById(2L)).thenReturn(Optional.of(item));
        when(items.findByIdForUpdate(2L)).thenReturn(Optional.of(item));
    }
    @Test void rentsWithServerCalculatedCostAfterAtomicClaim() {
        found();when(items.claimAvailable(2L)).thenReturn(true);
        when(rentals.create(any())).thenAnswer(call -> call.getArgument(0));
        Rental rental=service.create(request());
        assertEquals(new BigDecimal("7.50"),rental.getTotalCost());
        assertEquals(RentalStatus.ACTIVE,rental.getStatus());
        var order=inOrder(items,rentals);
        order.verify(items).findById(2L);order.verify(items).claimAvailable(2L);
        order.verify(items).findByIdForUpdate(2L);order.verify(rentals).create(any());
    }
    @Test void rejectsUnavailableItemWithoutCreatingRental() {
        found();assertThrows(ItemAlreadyRentedException.class,() -> service.create(request()));
        verifyNoInteractions(rentals);
    }
    @Test void rejectsMissingUserBeforeClaim() {
        assertThrows(RecordNotFoundException.class,() -> service.create(request()));
        verifyNoInteractions(items,rentals);
    }
    @Test void rejectsMissingItemBeforeClaim() {
        when(users.findById(1L)).thenReturn(Optional.of(user));
        assertThrows(RecordNotFoundException.class,() -> service.create(request()));
        verify(items,never()).claimAvailable(any());
    }
    @Test void rejectsEqualOrReversedDates() {
        assertThrows(InvalidRentalRequestException.class,() -> service.create(new RentalRequest(1L,2L,start,start)));
        assertThrows(InvalidRentalRequestException.class,() -> service.create(new RentalRequest(1L,2L,start,start.minusDays(1))));
        verifyNoInteractions(users,items,rentals);
    }
    @Test void preventsDuplicateReturnWithoutReleasingItem() {
        Rental active=new Rental(3L,1L,2L,start,start.plusDays(3),null,RentalStatus.ACTIVE,new BigDecimal("7.50"));
        when(rentals.findById(3L)).thenReturn(Optional.of(active));
        assertThrows(RentalNotActiveException.class,() -> service.returnRental(3L));
        verifyNoInteractions(items);
    }
    @Test void successfulReturnMarksRentalThenReleasesItem() {
        Rental active=new Rental(3L,1L,2L,start,start.plusDays(3),null,RentalStatus.ACTIVE,new BigDecimal("7.50"));
        Rental returned=new Rental(3L,1L,2L,start,start.plusDays(3),LocalDateTime.now(),RentalStatus.RETURNED,new BigDecimal("7.50"));
        when(rentals.findById(3L)).thenReturn(Optional.of(active),Optional.of(returned));
        when(rentals.markReturned(3L)).thenReturn(true);
        assertEquals(RentalStatus.RETURNED,service.returnRental(3L).getStatus());
        var order=inOrder(rentals,items);order.verify(rentals).findById(3L);
        order.verify(rentals).markReturned(3L);order.verify(items).release(2L);
    }

    @Test void rejectsDatesOutsideMysqlRangeBeforeClaim() {
        assertThrows(InvalidRentalRequestException.class, () -> service.create(new RentalRequest(
                1L, 2L, LocalDate.of(999, 12, 30), LocalDate.of(1000, 1, 1))));
        assertThrows(InvalidRentalRequestException.class, () -> service.create(new RentalRequest(
                1L, 2L, LocalDate.of(9999, 12, 31), LocalDate.of(10000, 1, 1))));
        verifyNoInteractions(users, items, rentals);
    }

    @Test void rejectsNullDatesAndMissingRental() {
        assertThrows(InvalidRentalRequestException.class,
                () -> service.create(new RentalRequest(1L, 2L, null, start)));
        assertThrows(RecordNotFoundException.class, () -> service.returnRental(99L));
        verifyNoInteractions(items, users);
    }

    @Test void costOverflowDoesNotCreateRental() {
        found();
        when(items.claimAvailable(2L)).thenReturn(true);
        Item expensive = new Item(2L, "Equipment", null, ItemCategory.TOOLS,
                new BigDecimal("99999999.99"), true);
        when(items.findByIdForUpdate(2L)).thenReturn(Optional.of(expensive));
        assertThrows(IllegalArgumentException.class, () -> service.create(request()));
        verifyNoInteractions(rentals);
    }
}
