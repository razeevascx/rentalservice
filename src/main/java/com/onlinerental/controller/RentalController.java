package com.onlinerental.controller;

import com.onlinerental.service.RentalService;
import com.onlinerental.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;
/** JSON endpoints for rentals. */
@RestController
@RequestMapping(value = "/api/v1/rentals", produces = "application/json")
public class RentalController {
    private final RentalService service;
    /**
     * Creates the rental controller.
     *
     * @param service business operations
     */
    public RentalController(RentalService service) {
        this.service = service;
    }
    /**
     * Lists rental records in ascending database ID order.
     *
     * @return response list
     */
    @GetMapping
    public List<RentalResponse> list() {
        return service.findAll().stream().map(RentalResponse::from).toList();
    }
    /**
     * Looks up a single rental by its database ID.
     *
     * @param id identifier
     * @return response
     */
    @GetMapping("/{id}")
    public RentalResponse get(@PathVariable Long id) {
        return RentalResponse.from(service.findById(id));
    }
    /**
     * Saves a new rental and returns the persisted record.
     *
     * @param request validated input
     * @return created response and Location
     */
    @PostMapping
    public ResponseEntity<RentalResponse> create(@Valid @RequestBody RentalRequest request) {
        var result = RentalResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/v1/rentals/"+result.id())).body(result);
    }
    /**
     * Returns an active rental.
     *
     * @param id identifier
     * @return returned rental
     */
    @PatchMapping("/{id}/return")
    public RentalResponse returnRental(@PathVariable Long id) {
        return RentalResponse.from(service.returnRental(id));
    }
}
