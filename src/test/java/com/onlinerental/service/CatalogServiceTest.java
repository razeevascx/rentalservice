package com.onlinerental.service;

import com.onlinerental.dao.ItemDAO;
import com.onlinerental.dao.UserDAO;
import com.onlinerental.dto.ItemRequest;
import com.onlinerental.dto.UserRequest;
import com.onlinerental.enums.ItemCategory;
import com.onlinerental.exception.RecordNotFoundException;
import com.onlinerental.model.Item;
import com.onlinerental.model.User;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CatalogServiceTest {
    private final UserDAO users = mock(UserDAO.class);
    private final ItemDAO items = mock(ItemDAO.class);
    private final UserService userService = new UserService(users);
    private final ItemService itemService = new ItemService(items);

    @Test
    void creatingUserTrimsMetadataAndUsesDatabaseGeneratedIdentity() {
        when(users.create(any())).thenAnswer(call -> call.getArgument(0));
        User user = userService.create(new UserRequest(" Alice ", "alice@example.com"));
        assertNull(user.getId());
        assertEquals("Alice", user.getName());
        assertEquals("alice@example.com", user.getEmail());
    }

    @Test
    void newItemAvailabilityIsServerControlled() {
        when(items.create(any())).thenAnswer(call -> call.getArgument(0));
        Item item = itemService.create(new ItemRequest(" Clean Code ", "A book",
                ItemCategory.BOOK, new BigDecimal("2.50")));
        assertTrue(item.isAvailable());
        assertEquals("Clean Code", item.getTitle());
        assertEquals(ItemCategory.BOOK, item.getCategory());
    }

    @Test
    void updatingRentedItemPreservesItsAvailability() {
        Item existing = new Item(2L, "Original", null, ItemCategory.BOOK, BigDecimal.ONE, false);
        Item updated = new Item(2L, "Revised", null, ItemCategory.BOOK, BigDecimal.TEN, false);
        when(items.findById(2L)).thenReturn(Optional.of(existing), Optional.of(updated));
        when(items.update(any())).thenReturn(true);
        Item result = itemService.update(2L, new ItemRequest("Revised", null, ItemCategory.BOOK, BigDecimal.TEN));
        assertFalse(result.isAvailable());
        ArgumentCaptor<Item> captured = ArgumentCaptor.forClass(Item.class);
        verify(items).update(captured.capture());
        assertFalse(captured.getValue().isAvailable());
    }

    @Test
    void updatingUserPreservesCreationTimestamp() {
        LocalDateTime created = LocalDateTime.of(2026, 11, 19, 12, 0);
        User existing = new User(1L, "Alice", "alice@example.com", created);
        when(users.findById(1L)).thenReturn(Optional.of(existing));
        when(users.update(any())).thenReturn(true);
        userService.update(1L, new UserRequest("Alice New", "new@example.com"));
        ArgumentCaptor<User> captured = ArgumentCaptor.forClass(User.class);
        verify(users).update(captured.capture());
        assertEquals(created, captured.getValue().getCreatedAt());
    }

    @Test
    void missingRecordsFailBeforeUpdateOrDelete() {
        assertThrows(RecordNotFoundException.class, () -> userService.delete(99L));
        assertThrows(RecordNotFoundException.class, () -> itemService.delete(99L));
        assertThrows(RecordNotFoundException.class,
                () -> userService.update(99L, new UserRequest("Alice", "alice@example.com")));
        verify(users, never()).delete(any());
        verify(items, never()).delete(any());
        verify(users, never()).update(any());
    }
}
