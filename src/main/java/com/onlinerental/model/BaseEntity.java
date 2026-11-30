package com.onlinerental.model;

/** Common immutable identity for persisted domain entities. */
public abstract class BaseEntity {
    private final Long id;

    /**
     * Validates the optional database identity.
     *
     * @param id database identity, or null before insertion
     * @throws IllegalArgumentException if a supplied ID is not positive
     */
    protected BaseEntity(Long id) {
        if (id != null && id <= 0) throw new IllegalArgumentException("Id must be positive");
        this.id = id;
    }

    /** {@return database identity, or null for a new entity} */
    public Long getId() { return id; }
}
