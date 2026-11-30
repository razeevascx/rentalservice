package com.onlinerental.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import com.onlinerental.model.Rental;
import com.onlinerental.enums.RentalStatus;

/** Prepared-statement persistence for rentals, using Spring-managed connections. */
@Repository
public class RentalDAO {
    private static final RowMapper<Rental> MAPPER = (rs, row) -> {
        var returnedAt = rs.getTimestamp("returned_at");
        return new Rental(rs.getLong("id"), rs.getLong("user_id"), rs.getLong("item_id"),
                rs.getDate("start_date").toLocalDate(), rs.getDate("due_date").toLocalDate(),
                returnedAt == null ? null : returnedAt.toLocalDateTime(),
                RentalStatus.valueOf(rs.getString("status")), rs.getBigDecimal("total_cost"));
    };
    private final JdbcTemplate jdbc;

    /**
     * Creates the rental data access object.
     *
     * @param jdbc shared transaction-aware JDBC template
     */
    public RentalDAO(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /**
     * Saves a new rental and returns the persisted record.
     *
     * @param value entity to insert
     * @return inserted entity with generated identity
     */
    public Rental create(Rental value) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO rentals (user_id, item_id, start_date, due_date, returned_at, status, total_cost) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, value.getUserId());
            ps.setLong(2, value.getItemId());
            ps.setDate(3, java.sql.Date.valueOf(value.getStartDate()));
            ps.setDate(4, java.sql.Date.valueOf(value.getDueDate()));
            ps.setTimestamp(5, value.getReturnedAt() == null ? null : java.sql.Timestamp.valueOf(value.getReturnedAt()));
            ps.setString(6, value.getStatus().name());
            ps.setBigDecimal(7, value.getTotalCost());
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return a generated identity");
        }
        return findById(key.longValue()).orElseThrow();
    }

    /**
     * Looks up a single rental by its database ID.
     *
     * @param id identity
     * @return entity, if present
     */
    public Optional<Rental> findById(Long id) {
        return jdbc.query("SELECT * FROM rentals WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    /**
     * Lists rental records in ascending database ID order.
     *
     * @return all entities ordered by identity
     */
    public List<Rental> findAll() { return jdbc.query("SELECT * FROM rentals ORDER BY id", MAPPER); }

    /**
     * Atomically transitions one active rental; invoke inside the return transaction.
     *
     * @param id rental identity
     * @return true only for the transaction that returned the rental
     */
    public boolean markReturned(Long id) {
        return jdbc.update(
                "UPDATE rentals SET status = 'RETURNED', returned_at = CURRENT_TIMESTAMP WHERE id = ? AND status = 'ACTIVE'",
                id) == 1;
    }
}
