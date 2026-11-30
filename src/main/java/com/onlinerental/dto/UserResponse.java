package com.onlinerental.dto;

import com.onlinerental.model.User;
import java.time.LocalDateTime;
/**
 * User representation.
 *
 * @param id identifier
 * @param name name
 * @param email email
 * @param createdAt creation time
 */
public record UserResponse(Long id, String name, String email, LocalDateTime createdAt) {
    /**
     * Maps a domain user.
     *
     * @param user source
     * @return response
     */
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt());
    }
}
