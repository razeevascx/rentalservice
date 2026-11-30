package com.onlinerental.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

/** Educational aggregation using a list and index; never the REST database source of truth. */
public final class RentalCatalog {
    /** Creates an empty catalog with an independent insertion order and ID index. */
    public RentalCatalog() { }

    private final ArrayList<Item> items = new ArrayList<>();
    private final HashMap<Long, Item> index = new HashMap<>();

    /**
     * Adds the item to both the ordered catalog and its ID index.
     *
     * @param item independently existing persisted item to add
     * @throws IllegalArgumentException for missing or duplicate identity
     */
    public void add(Item item) {
        if (item == null || item.getId() == null || index.containsKey(item.getId()))
            throw new IllegalArgumentException("A unique persisted item is required");
        items.add(item);
        index.put(item.getId(), item);
    }

    /** {@return immutable snapshot in insertion order} */
    public List<Item> getItems() { return List.copyOf(items); }

    /**
     * Looks up an item in the catalog index.
     *
     * @param id item identity
     * @return matching item, if present
     */
    public Optional<Item> findById(Long id) { return Optional.ofNullable(index.get(id)); }

    /**
     * Removes the item from both catalog collections.
     *
     * @param id item identity
     * @return whether an item was removed from both collections
     */
    public boolean remove(Long id) {
        Item removed = index.remove(id);
        if (removed == null) return false;
        items.remove(removed);
        return true;
    }
}
