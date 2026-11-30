package com.onlinerental.dto;

import jakarta.validation.constraints.*;
/**
 * Validated user input.
 *
 * @param name display name
 * @param email unique email address
 */
public record UserRequest(@NotBlank @Size(max = 120) String name,
                          @NotBlank @Email @Size(max = 255) String email) {}
