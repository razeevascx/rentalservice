package com.onlinerental.service;

import com.onlinerental.dao.ItemDAO;
import com.onlinerental.dto.ItemRequest;
import com.onlinerental.model.Item;
import com.onlinerental.exception.RecordNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
/** Coordinates item CRUD and missing-resource checks. */
@Service
public class ItemService {
    private final ItemDAO dao;
    /**
     * Creates the item service.
     *
     * @param dao persistence gateway
     */
    public ItemService(ItemDAO dao) {
        this.dao = dao;
    }
    /**
     * Lists item records in ascending database ID order.
     *
     * @return all items
     */
    public List<Item> findAll() {
        return dao.findAll();
    }
    /**
     * Looks up a single item by its database ID.
     *
     * @param id identifier
     * @return record
     * @throws RecordNotFoundException when absent
     */
    public Item findById(Long id) {
        return dao.findById(id).orElseThrow(() -> new RecordNotFoundException("Item not found"));
    }
    /**
     * Saves a new item and returns the persisted record.
     *
     * @param request validated metadata
     * @return saved record
     */
    public Item create(ItemRequest request) {
        return dao.create(new Item(null, request.title().trim(), request.description(), request.category(), request.dailyRate(), true));
    }
    /**
     * Replaces catalog metadata while preserving rental availability.
     *
     * @param id identifier
     * @param request metadata
     * @return updated record
     * @throws RecordNotFoundException if the item no longer exists
     */
    @Transactional
    public Item update(Long id, ItemRequest request) {
        Item existing = findById(id);
        if (!dao.update(new Item(id, request.title().trim(), request.description(), request.category(), request.dailyRate(), existing.isAvailable()))) throw new RecordNotFoundException("Item not found");
        return findById(id);
    }
    /**
     * Deletes the item if no rental history references it.
     *
     * @param id identifier
     * @throws RecordNotFoundException if the item no longer exists
     * @throws org.springframework.dao.DataIntegrityViolationException if rental history references the row
     */
    @Transactional
    public void delete(Long id) {
        findById(id);
        if (!dao.delete(id)) throw new RecordNotFoundException("Item not found");
    }
}
