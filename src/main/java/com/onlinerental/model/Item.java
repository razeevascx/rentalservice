package com.onlinerental.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.onlinerental.enums.ItemCategory;
import com.onlinerental.interfaces.Rentable;
import com.onlinerental.util.RentalCalculator;

/** Immutable item domain state with constructor validation. */
public final class Item extends BaseEntity implements Rentable {
    private final String title;
    private final String description;
    private final ItemCategory category;
    private final BigDecimal dailyRate;
    private final boolean available;

    /**
     * Creates the item snapshot from its stored fields.
     *
     * @param id database identity, or null for a new entity
     * @param title display title in the catalog
     * @param description optional catalog description
     * @param category inventory classification
     * @param dailyRate nonnegative daily charge with at most two decimal places
     * @param available whether the item can currently be claimed
     * @throws IllegalArgumentException if a value violates domain constraints
     */
    public Item(Long id, String title, String description, ItemCategory category, BigDecimal dailyRate, boolean available) {
        super(id);
        if (title == null || title.isBlank() || title.length() > 200) throw new IllegalArgumentException("Invalid title");
        if (description != null && description.length() > 10000) throw new IllegalArgumentException("Description is too long");
        if (category == null) throw new IllegalArgumentException("Category is required");
        RentalCalculator.validateDailyRate(dailyRate);
        this.title = title;
        this.description = description;
        this.category = category;
        this.dailyRate = dailyRate;
        this.available = available;
    }

    /** {@return display title in the catalog} */
    public String getTitle() { return title; }

    /** {@return optional catalog description} */
    public String getDescription() { return description; }

    /** {@return inventory classification} */
    public ItemCategory getCategory() { return category; }

    /** {@return nonnegative daily charge with at most two decimal places} */
    public BigDecimal getDailyRate() { return dailyRate; }

    /** {@return whether the item can currently be claimed} */
    public boolean isAvailable() { return available; }

    /** {@inheritDoc} */
    @Override
    public BigDecimal calculateRentalCost(LocalDate start, LocalDate due) {
        return RentalCalculator.calculate(dailyRate, start, due);
    }
}
