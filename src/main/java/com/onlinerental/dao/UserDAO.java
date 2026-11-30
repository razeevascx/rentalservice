package com.onlinerental.dao;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import com.onlinerental.model.User;

/** Prepared-statement persistence for users, using Spring-managed connections. */
@Repository
public class UserDAO {
    private static final RowMapper<User> MAPPER = (rs, row) -> new User(
            rs.getLong("id"), rs.getString("name"), rs.getString("email"),
            rs.getTimestamp("created_at").toLocalDateTime());
    private final JdbcTemplate jdbc;

    /**
     * Creates the user data access object.
     *
     * @param jdbc shared transaction-aware JDBC template
     */
    public UserDAO(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    /**
     * Saves a new user and returns the persisted record.
     *
     * @param value entity to insert
     * @return inserted entity with generated identity
     */
    public User create(User value) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO users (name, email) VALUES (?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, value.getName());
            ps.setString(2, value.getEmail());
            return ps;
        }, keys);
        Number key = keys.getKey();
        if (key == null) {
            throw new IllegalStateException("Database did not return a generated identity");
        }
        return findById(key.longValue()).orElseThrow();
    }

    /**
     * Looks up a single user by its database ID.
     *
     * @param id identity
     * @return entity, if present
     */
    public Optional<User> findById(Long id) {
        return jdbc.query("SELECT * FROM users WHERE id = ?", MAPPER, id).stream().findFirst();
    }

    /**
     * Lists user records in ascending database ID order.
     *
     * @return all entities ordered by identity
     */
    public List<User> findAll() { return jdbc.query("SELECT * FROM users ORDER BY id", MAPPER); }

    /**
     * Replaces the display name and email while preserving the creation time.
     *
     * @param value replacement name and email; identity and creation timestamp are preserved
     * @return whether the row exists
     */
    public boolean update(User value) {
        return jdbc.update("UPDATE users SET name = ?, email = ? WHERE id = ?",
                value.getName(), value.getEmail(), value.getId()) == 1;
    }

    /**
     * Deletes the user if no rental history references it.
     *
     * @param id identity
     * @return whether a row was deleted; foreign keys preserve rental history
     */
    public boolean delete(Long id) { return jdbc.update("DELETE FROM users WHERE id = ?", id) == 1; }
}
