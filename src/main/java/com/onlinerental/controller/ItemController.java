package com.onlinerental.controller;

import com.onlinerental.service.ItemService;
import com.onlinerental.dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;
/** JSON endpoints for items. */
@RestController
@RequestMapping(value = "/api/v1/items", produces = "application/json")
public class ItemController {
    private final ItemService service;
    /**
     * Creates the item controller.
     *
     * @param service business operations
     */
    public ItemController(ItemService service) {
        this.service = service;
    }
    /**
     * Lists item records in ascending database ID order.
     *
     * @return response list
     */
    @GetMapping
    public List<ItemResponse> list() {
        return service.findAll().stream().map(ItemResponse::from).toList();
    }
    /**
     * Looks up a single item by its database ID.
     *
     * @param id identifier
     * @return response
     */
    @GetMapping("/{id}")
    public ItemResponse get(@PathVariable Long id) {
        return ItemResponse.from(service.findById(id));
    }
    /**
     * Saves a new item and returns the persisted record.
     *
     * @param request validated input
     * @return created response and Location
     */
    @PostMapping
    public ResponseEntity<ItemResponse> create(@Valid @RequestBody ItemRequest request) {
        var result = ItemResponse.from(service.create(request));
        return ResponseEntity.created(URI.create("/api/v1/items/"+result.id())).body(result);
    }
    /**
     * Replaces catalog metadata while preserving rental availability.
     *
     * @param id identifier
     * @param request validated input
     * @return updated response
     */
    @PutMapping("/{id}")
    public ItemResponse update(@PathVariable Long id, @Valid @RequestBody ItemRequest request) {
        return ItemResponse.from(service.update(id, request));
    }
    /**
     * Deletes the item if no rental history references it.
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
