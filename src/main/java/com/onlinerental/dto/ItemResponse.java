package com.onlinerental.dto;

import com.onlinerental.model.Item;
import com.onlinerental.enums.ItemCategory;
import java.math.BigDecimal;
/**
 * Item representation.
 *
 * @param id identifier
 * @param title title
 * @param description description
 * @param category category
 * @param dailyRate daily charge
 * @param available rental availability
 */
public record ItemResponse(Long id, String title, String description, ItemCategory category, BigDecimal dailyRate, boolean available) {
    /**
     * Maps a domain item.
     *
     * @param item source
     * @return response
     */
    public static ItemResponse from(Item item) {
        return new ItemResponse(item.getId(), item.getTitle(), item.getDescription(), item.getCategory(), item.getDailyRate(), item.isAvailable());
    }
}
