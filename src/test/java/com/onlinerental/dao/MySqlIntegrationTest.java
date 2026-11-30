package com.onlinerental.dao;

import com.onlinerental.dto.RentalRequest;
import com.onlinerental.enums.ItemCategory;
import com.onlinerental.enums.RentalStatus;
import com.onlinerental.exception.RentalNotActiveException;
import com.onlinerental.exception.ItemAlreadyRentedException;
import com.onlinerental.model.Item;
import com.onlinerental.model.Rental;
import com.onlinerental.model.User;
import com.onlinerental.service.RentalService;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:mysql://localhost:3307/online_rental_test?connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true",
    "spring.datasource.username=rental", "spring.datasource.password=rental_test_password"
})
@EnabledIfEnvironmentVariable(named = "RUN_MYSQL_TESTS", matches = "true")
class MySqlIntegrationTest {
    @LocalServerPort int port;
    @Autowired UserDAO users;
    @Autowired ItemDAO items;
    @Autowired RentalService service;
    @Autowired JdbcTemplate jdbc;
    @MockitoSpyBean RentalDAO rentals;
    private User user;
    private Item item;
    private static final LocalDate START = LocalDate.of(2026, 11, 20);

    @BeforeEach
    void fixtures() {
        user = users.create(new User(null, "Integration renter", UUID.randomUUID() + "@example.com", null));
        item = items.create(new Item(null, "Clean Code", "Programming book", ItemCategory.BOOK, new BigDecimal("2.50"), true));
    }

    @AfterEach
    void cleanupOnlyThisTestsFixtures() {
        reset(rentals);
        if (item != null) {
            jdbc.update("DELETE FROM rentals WHERE item_id = ?", item.getId());
            items.delete(item.getId());
        }
        if (user != null) users.delete(user.getId());
    }

    private RentalRequest request() {
        return new RentalRequest(user.getId(), item.getId(), START, START.plusDays(3));
    }

    @Test
    void generatedKeysCrudUniqueConstraintsAndParametersWorkOnMySql() {
        assertNotNull(user.getId());
        assertNotNull(user.getCreatedAt());
        assertEquals(ItemCategory.BOOK, items.findById(item.getId()).orElseThrow().getCategory());
        assertTrue(users.findAll().stream().anyMatch(value -> value.getId().equals(user.getId())));
        assertTrue(items.findAll().stream().anyMatch(value -> value.getId().equals(item.getId())));
        String sqlText = "O'Reilly'; DROP TABLE items; --";
        assertTrue(users.update(new User(user.getId(), sqlText, user.getEmail(), user.getCreatedAt())));
        assertEquals(sqlText, users.findById(user.getId()).orElseThrow().getName());
        assertTrue(items.update(new Item(item.getId(), sqlText, null, ItemCategory.TOOLS, BigDecimal.ZERO, false)));
        Item updated = items.findById(item.getId()).orElseThrow();
        assertEquals(sqlText, updated.getTitle());
        assertTrue(updated.isAvailable(), "Metadata update must not overwrite rental availability");
        assertNull(updated.getDescription());
        assertThrows(DataIntegrityViolationException.class,
            () -> users.create(new User(null, "Duplicate", user.getEmail(), null)));
        assertTrue(items.delete(item.getId()));
        assertTrue(items.findById(item.getId()).isEmpty());
        assertFalse(items.delete(item.getId()));
        assertFalse(items.update(updated));
        assertTrue(users.delete(user.getId()));
        assertTrue(users.findById(user.getId()).isEmpty());
        assertFalse(users.delete(user.getId()));
        assertFalse(users.update(user));
    }

    @Test
    void historyForeignKeysReturnAndDuplicateReturnAreEnforced() {
        Rental rental = service.create(request());
        assertEquals(new BigDecimal("7.50"), rental.getTotalCost());
        assertEquals(RentalStatus.ACTIVE, rental.getStatus());
        assertNull(rental.getReturnedAt());
        assertFalse(items.findById(item.getId()).orElseThrow().isAvailable());
        assertThrows(DataIntegrityViolationException.class, () -> users.delete(user.getId()));
        assertThrows(DataIntegrityViolationException.class, () -> items.delete(item.getId()));
        Rental returned = service.returnRental(rental.getId());
        assertEquals(RentalStatus.RETURNED, returned.getStatus());
        assertNotNull(returned.getReturnedAt());
        assertTrue(items.findById(item.getId()).orElseThrow().isAvailable());
        assertThrows(RentalNotActiveException.class, () -> service.returnRental(rental.getId()));
        assertEquals(1, rentals.findAll().stream().filter(value -> value.getItemId().equals(item.getId())).count());
        Rental next = service.create(request());
        assertThrows(RentalNotActiveException.class, () -> service.returnRental(rental.getId()));
        assertFalse(items.findById(item.getId()).orElseThrow().isAvailable(),
            "Returning old history must never release a newer rental's item");
        assertEquals(RentalStatus.ACTIVE, rentals.findById(next.getId()).orElseThrow().getStatus());
    }

    @Test
    void insertFailureRollsBackClaimInTheServiceTransaction() {
        doThrow(new DataIntegrityViolationException("Injected insert failure"))
            .when(rentals).create(any(Rental.class));
        assertThrows(DataIntegrityViolationException.class, () -> service.create(request()));
        assertTrue(items.findById(item.getId()).orElseThrow().isAvailable());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM rentals WHERE item_id = ?", Integer.class, item.getId()));
    }

    @Test
    void foreignKeyRejectsUnknownRenter() {
        assertThrows(DataIntegrityViolationException.class, () -> rentals.create(new Rental(
            null, Long.MAX_VALUE, item.getId(), START, START.plusDays(1), null,
            RentalStatus.ACTIVE, new BigDecimal("2.50"))));
    }

    @Test
    void httpRentalAndReturnRoundTripPersistTheirState() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            String root = "http://localhost:" + port + "/api/v1";
            String body = "{\"userId\":" + user.getId() + ",\"itemId\":" + item.getId()
                + ",\"startDate\":\"2026-11-20\",\"dueDate\":\"2026-11-23\"}";
            var create = HttpRequest.newBuilder(URI.create(root + "/rentals"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var created = client.send(create, HttpResponse.BodyHandlers.ofString());
            assertEquals(201, created.statusCode(), created.body());
            Rental saved = rentals.findAll().stream()
                .filter(value -> value.getItemId().equals(item.getId())).findFirst().orElseThrow();
            assertTrue(created.headers().firstValue("Location").orElseThrow().endsWith("/rentals/" + saved.getId()));
            assertFalse(items.findById(item.getId()).orElseThrow().isAvailable());
            assertEquals(409, client.send(create, HttpResponse.BodyHandlers.ofString()).statusCode());
            var returnRequest = HttpRequest.newBuilder(URI.create(root + "/rentals/" + saved.getId() + "/return"))
                .method("PATCH", HttpRequest.BodyPublishers.noBody()).build();
            var returned = client.send(returnRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, returned.statusCode(), returned.body());
            assertTrue(returned.body().contains("RETURNED"));
            assertEquals(RentalStatus.RETURNED, rentals.findById(saved.getId()).orElseThrow().getStatus());
            assertTrue(items.findById(item.getId()).orElseThrow().isAvailable());
            assertEquals(409, client.send(returnRequest, HttpResponse.BodyHandlers.ofString()).statusCode());
            var delete = HttpRequest.newBuilder(URI.create(root + "/items/" + item.getId())).DELETE().build();
            assertEquals(409, client.send(delete, HttpResponse.BodyHandlers.ofString()).statusCode());
        }
    }

    @Test
    void httpRejectsClientControlledStateAndNumericEnums() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            String endpoint = "http://localhost:" + port + "/api/v1/items";
            for (String body : List.of(
                    "{\"title\":\"Invalid\",\"category\":\"BOOK\",\"dailyRate\":1,\"available\":false}",
                    "{\"title\":\"Invalid\",\"category\":0,\"dailyRate\":1}")) {
                var request = HttpRequest.newBuilder(URI.create(endpoint))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(400, response.statusCode(), response.body());
            }
        }
    }

    @Test
    void simultaneousRentRequestsHaveExactlyOneWinner() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var tasks = List.of(workers.submit(() -> attemptRent(ready, start)),
                                workers.submit(() -> attemptRent(ready, start)));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            int winners = 0;
            for (var task : tasks) if (task.get(20, TimeUnit.SECONDS)) winners++;
            assertEquals(1, winners);
        } finally {
            start.countDown();
        }
        assertEquals(1, jdbc.queryForObject(
            "SELECT COUNT(*) FROM rentals WHERE item_id = ? AND status = 'ACTIVE'", Integer.class, item.getId()));
        assertFalse(items.findById(item.getId()).orElseThrow().isAvailable());
    }

    private boolean attemptRent(CountDownLatch ready, CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start signal timed out");
        try {
            service.create(request());
            return true;
        } catch (ItemAlreadyRentedException expected) {
            return false;
        }
    }
}
