package com.onlinerental.model;

import com.onlinerental.enums.ItemCategory;
import com.onlinerental.enums.RentalStatus;
import com.onlinerental.interfaces.Rentable;
import com.onlinerental.util.RentalCalculator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DomainTest {
    private final LocalDate start = LocalDate.of(2026, 11, 20);

    private Item item(Long id) {
        return new Item(id, "Clean Code", "Programming book", ItemCategory.BOOK, new BigDecimal("2.50"), true);
    }

    @Test
    void booksUseRentablePolymorphismAndExactDecimals() {
        Rentable rentable = item(1L);
        assertEquals(new BigDecimal("2.50"), rentable.calculateRentalCost(start, start.plusDays(1)));
        assertEquals(new BigDecimal("7.50"), rentable.calculateRentalCost(start, start.plusDays(3)));
        assertEquals(ItemCategory.BOOK, item(1L).getCategory());
        assertInstanceOf(BaseEntity.class, item(1L));
    }

    @Test
    void calculationsRejectInvalidDatesRatesAndOverflow() {
        assertThrows(IllegalArgumentException.class, () -> RentalCalculator.calculate(BigDecimal.ONE, start, start));
        assertThrows(IllegalArgumentException.class, () -> RentalCalculator.calculate(BigDecimal.ONE, start, start.minusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> RentalCalculator.calculate(new BigDecimal("-1"), start, start.plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> RentalCalculator.calculate(new BigDecimal("1.001"), start, start.plusDays(1)));
        assertThrows(IllegalArgumentException.class, () -> RentalCalculator.calculate(new BigDecimal("99999999.99"), start, start.plusDays(2)));
        assertEquals(new BigDecimal("0.00"), RentalCalculator.calculate(BigDecimal.ZERO, start, start.plusDays(1)));
    }

    @Test
    void catalogMaintainsListAndMapWithoutExposingMutableState() {
        RentalCatalog catalog = new RentalCatalog();
        Item first = item(1L);
        catalog.add(first);
        catalog.add(item(2L));
        assertSame(first, catalog.findById(1L).orElseThrow());
        assertEquals(1L, catalog.getItems().getFirst().getId());
        assertThrows(UnsupportedOperationException.class, () -> catalog.getItems().clear());
        assertThrows(IllegalArgumentException.class, () -> catalog.add(first));
        assertThrows(IllegalArgumentException.class, () -> catalog.add(item(null)));
        assertTrue(catalog.remove(1L));
        assertFalse(catalog.remove(1L));
        assertTrue(catalog.findById(1L).isEmpty());
        assertEquals(1, catalog.getItems().size());
    }

    @Test
    void constructorsEnforceIdentityAndState() {
        assertThrows(IllegalArgumentException.class, () -> item(-1L));
        assertThrows(IllegalArgumentException.class, () -> new User(null, " ", "a@example.com", null));
        assertThrows(IllegalArgumentException.class, () -> new User(null, "A", "invalid", null));
        assertThrows(IllegalArgumentException.class, () -> new Item(null, "", null, ItemCategory.BOOK, BigDecimal.ONE, true));
        User user = new User(1L, "Ada", "ada@example.com", LocalDateTime.now());
        assertEquals("ada@example.com", user.getEmail());
        Rental rental = new Rental(1L, user.getId(), 2L, start, start.plusDays(2), null, RentalStatus.ACTIVE, new BigDecimal("5.00"));
        assertEquals(new RentalPeriod(start, start.plusDays(2)), rental.getPeriod());
        assertEquals(start.plusDays(2), rental.getDueDate());
        assertThrows(IllegalArgumentException.class, () -> new Rental(null, 1L, 2L, start, start.plusDays(1), null, RentalStatus.RETURNED, BigDecimal.ONE));
    }

    @Test
    void periodsMatchMysqlDateRangeAndRejectNullEndpoints() {
        assertEquals(LocalDate.of(1000, 1, 1),
                new RentalPeriod(LocalDate.of(1000, 1, 1), LocalDate.of(9999, 12, 31)).startDate());
        assertThrows(IllegalArgumentException.class,
                () -> new RentalPeriod(LocalDate.of(999, 12, 31), start));
        assertThrows(IllegalArgumentException.class,
                () -> new RentalPeriod(start, LocalDate.of(10000, 1, 1)));
        assertThrows(IllegalArgumentException.class, () -> new RentalPeriod(null, start));
        assertThrows(IllegalArgumentException.class, () -> new RentalPeriod(start, null));
        assertThrows(IllegalArgumentException.class,
                () -> RentalCalculator.calculate(BigDecimal.ZERO, start, LocalDate.of(10000, 1, 1)));
    }

    @Test
    void metadataAndRentalConstructorsRejectInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new Item(null, "Valid", null, null, BigDecimal.ONE, true));
        assertThrows(IllegalArgumentException.class,
                () -> new Item(null, "Valid", "x".repeat(10001), ItemCategory.BOOK, BigDecimal.ONE, true));
        assertThrows(IllegalArgumentException.class,
                () -> new Item(null, "Valid", null, ItemCategory.BOOK, null, true));
        assertThrows(IllegalArgumentException.class,
                () -> new User(null, "x".repeat(121), "a@example.com", null));
        assertThrows(IllegalArgumentException.class,
                () -> new Rental(null, 0L, 1L, start, start.plusDays(1), null,
                        RentalStatus.ACTIVE, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new Rental(null, 1L, 1L, start, start.plusDays(1), LocalDateTime.now(),
                        RentalStatus.ACTIVE, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new Rental(null, 1L, 1L, start, start.plusDays(1), null,
                        RentalStatus.ACTIVE, new BigDecimal("1.001")));
    }

}
