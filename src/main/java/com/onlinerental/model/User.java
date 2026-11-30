package com.onlinerental.model;

import java.time.LocalDateTime;

/** Immutable user domain state with constructor validation. */
public final class User extends BaseEntity {
    private final String name;
    private final String email;
    private final LocalDateTime createdAt;

    /**
     * Creates the user snapshot from its stored fields.
     *
     * @param id database identity, or null for a new entity
     * @param name display name of the renter
     * @param email unique contact email
     * @param createdAt database creation time, or null before insertion
     * @throws IllegalArgumentException if a value violates domain constraints
     */
    public User(Long id, String name, String email, LocalDateTime createdAt) {
        super(id);
        if (name == null || name.isBlank() || name.length() > 120) throw new IllegalArgumentException("Invalid name");
        if (email == null || email.isBlank() || email.length() > 255 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) throw new IllegalArgumentException("Invalid email");
        this.name = name;
        this.email = email;
        this.createdAt = createdAt;
    }

    /** {@return display name of the renter} */
    public String getName() { return name; }

    /** {@return unique contact email} */
    public String getEmail() { return email; }

    /** {@return database creation time, or null before insertion} */
    public LocalDateTime getCreatedAt() { return createdAt; }
}
