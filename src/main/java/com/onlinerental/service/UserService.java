package com.onlinerental.service;

import com.onlinerental.dao.UserDAO;
import com.onlinerental.dto.UserRequest;
import com.onlinerental.model.User;
import com.onlinerental.exception.RecordNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
/** Coordinates user CRUD and missing-resource checks. */
@Service
public class UserService {
    private final UserDAO dao;
    /**
     * Creates the user service.
     *
     * @param dao persistence gateway
     */
    public UserService(UserDAO dao) {
        this.dao = dao;
    }
    /**
     * Lists user records in ascending database ID order.
     *
     * @return all users
     */
    public List<User> findAll() {
        return dao.findAll();
    }
    /**
     * Looks up a single user by its database ID.
     *
     * @param id identifier
     * @return record
     * @throws RecordNotFoundException when absent
     */
    public User findById(Long id) {
        return dao.findById(id).orElseThrow(() -> new RecordNotFoundException("User not found"));
    }
    /**
     * Saves a new user and returns the persisted record.
     *
     * @param request validated metadata
     * @return saved record
     */
    public User create(UserRequest request) {
        return dao.create(new User(null, request.name().trim(), request.email().trim(), null));
    }
    /**
     * Replaces the display name and email while preserving the creation time.
     *
     * @param id identifier
     * @param request metadata
     * @return updated record
     * @throws RecordNotFoundException if the user no longer exists
     */
    @Transactional
    public User update(Long id, UserRequest request) {
        User existing = findById(id);
        if (!dao.update(new User(id, request.name().trim(), request.email().trim(), existing.getCreatedAt()))) throw new RecordNotFoundException("User not found");
        return findById(id);
    }
    /**
     * Deletes the user if no rental history references it.
     *
     * @param id identifier
     * @throws RecordNotFoundException if the user no longer exists
     * @throws org.springframework.dao.DataIntegrityViolationException if rental history references the row
     */
    @Transactional
    public void delete(Long id) {
        findById(id);
        if (!dao.delete(id)) throw new RecordNotFoundException("User not found");
    }
}
