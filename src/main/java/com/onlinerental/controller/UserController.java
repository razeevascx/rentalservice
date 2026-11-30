package com.onlinerental.controller;

import com.onlinerental.service.UserService;
import com.onlinerental.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;
/** JSON endpoints for users. */
@RestController
@RequestMapping(value = "/api/v1/users", produces = "application/json")
public class UserController {
    private final UserService service;
    /**
     * Creates the user controller.
     *
     * @param service business operations
     */
    public UserController(UserService service) {
        this.service = service;
    }
    /**
     * Lists user records in ascending database ID order.
     *
     * @return response list
     */
    @GetMapping
    public List<UserResponse> list() {
        return service.findAll().stream().map(UserResponse::from).toList();
    }
    /**
     * Looks up a single user by its database ID.
     *
     * @param id identifier
     * @return response
     */
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return UserResponse.from(service.findById(id));
    }
    /**
     * Saves a new user and returns the persisted record.
     *
     * @param request validated input
     * @return created response and Location
     */
    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request) {
        var result = UserResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/v1/users/"+result.id())).body(result);
    }
    /**
     * Replaces the display name and email while preserving the creation time.
     *
     * @param id identifier
     * @param request validated input
     * @return updated response
     */
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserRequest request) {
        return UserResponse.from(service.update(id, request));
    }
    /**
     * Deletes the user if no rental history references it.
     *
     * @param id identifier
     * @return empty response
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
