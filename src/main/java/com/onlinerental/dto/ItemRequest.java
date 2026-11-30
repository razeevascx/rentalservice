package com.onlinerental.dto;

import com.onlinerental.enums.ItemCategory;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
/**
 * Item metadata; availability is managed by rental transactions.
 *
 * @param title item title
 * @param description optional description
 * @param category category
 * @param dailyRate nonnegative daily charge
 */
public record ItemRequest(@NotBlank @Size(max = 200) String title,
                          @Size(max = 10000) String description,
                          @NotNull ItemCategory category,
                          @NotNull @DecimalMin("0.00") @DecimalMax("99999999.99") @Digits(integer = 8, fraction = 2) BigDecimal dailyRate) {}
