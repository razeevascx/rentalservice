package com.onlinerental.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import com.onlinerental.model.Item;
import com.onlinerental.enums.ItemCategory;

/** Prepared-statement persistence for items, using Spring-managed connections. */
@Repository
public class ItemDAO {
    private static final RowMapper<Item> MAPPER = (rs, row) -> new Item(
            rs.getLong("id"), rs.getString("title"), rs.getString("description"),
            ItemCategory.valueOf(rs.getString("category")), rs.getBigDecimal("daily_rate"),
            rs.getBoolean("available"));
    private final JdbcTemplate jdbc;

    /**
     * Creates the item data access object.
     *
     * @param jdbc shared transaction-aware JDBC template
     */
    public ItemDAO(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /**
     * Saves a new item and returns the persisted record.
     *
     * @param value entity to insert
     * @return inserted entity with generated identity
     */
    public Item create(Item value) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO items (title, description, category, daily_rate, available) VALUES (?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, value.getTitle());
            ps.setString(2, value.getDescription());
            ps.setString(3, value.getCategory().name());
            ps.setBigDecimal(4, value.getDailyRate());
            ps.setBoolean(5, value.isAvailable());
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return a generated identity");
        }
        return findById(key.longValue()).orElseThrow();
    }

    /**
     * Looks up a single item by its database ID.
     *
     * @param id identity
     * @return entity, if present
     */
    public Optional<Item> findById(Long id) {
        return jdbc.query("SELECT * FROM items WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    /**
     * Locks the item row until the calling transaction completes.
     *
     * @param id identity
     * @return current item locked until the surrounding transaction completes
     */
    public Optional<Item> findByIdForUpdate(Long id) {
        return jdbc.query("SELECT * FROM items WHERE id = ? FOR UPDATE", MAPPER, id).stream().findFirst();
    }

    /**
     * Lists item records in ascending database ID order.
     *
     * @return all entities ordered by identity
     */
    public List<Item> findAll() { return jdbc.query("SELECT * FROM items ORDER BY id", MAPPER); }

    /**
     * Replaces catalog metadata while preserving rental availability.
     *
     * @param value replacement metadata; availability is managed only by rental operations
     * @return whether the row exists
     */
    public boolean update(Item value) {
        return jdbc.update("UPDATE items SET title = ?, description = ?, category = ?, daily_rate = ? WHERE id = ?",
                value.getTitle(), value.getDescription(), value.getCategory().name(),
                value.getDailyRate(), value.getId()) == 1;
    }

    /**
     * Deletes the item if no rental history references it.
     *
     * @param id identity
     * @return whether a row was deleted; foreign keys preserve rental history
     */
    public boolean delete(Long id) { return jdbc.update("DELETE FROM items WHERE id = ?", id) == 1; }

    /**
     * Atomically claims an available item; invoke inside the rental creation transaction.
     *
     * @param id identity
     * @return true only for the transaction that acquired the item
     */
    public boolean claimAvailable(Long id) {
        return jdbc.update("UPDATE items SET available = false WHERE id = ? AND available = true", id) == 1;
    }

    /**
     * Restores availability within the transaction that returns the rental.
     *
     * @param id item identity; invoke only after a successful rental state transition
     */
    public void release(Long id) {
        if (jdbc.update("UPDATE items SET available = true WHERE id = ?", id) != 1) {
            throw new IllegalStateException("Rental item is missing");
        }
    }
}
