package com.onlinerental.controller;

import com.onlinerental.dto.*;
import com.onlinerental.enums.*;
import com.onlinerental.exception.*;
import com.onlinerental.model.*;
import com.onlinerental.service.*;
import org.junit.jupiter.api.*;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ApiControllerTest {
    private final UserService users=mock(UserService.class);
    private final ItemService items=mock(ItemService.class);
    private final RentalService rentals=mock(RentalService.class);
    private MockMvc mvc;
    private final User user=new User(1L,"Alice","alice@example.com",LocalDateTime.of(2026,11,19,12,0));
    @BeforeEach void setup() {
        mvc=MockMvcBuilders.standaloneSetup(new UserController(users),new ItemController(items),new RentalController(rentals))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }
    @Test void userCrudUsesCorrectStatusesAndLocation() throws Exception {
        when(users.create(any())).thenReturn(user);when(users.findAll()).thenReturn(List.of(user));
        when(users.findById(1L)).thenReturn(user);when(users.update(eq(1L),any())).thenReturn(user);
        String body="{\"name\":\"Alice\",\"email\":\"alice@example.com\"}";
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andExpect(header().string("Location","/api/v1/users/1")).andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/api/v1/users")).andExpect(status().isOk()).andExpect(jsonPath("$[0].name").value("Alice"));
        mvc.perform(get("/api/v1/users/1")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/users/1").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/users/1")).andExpect(status().isNoContent());
    }
    @Test void itemCrudReturnsBookCategory() throws Exception {
        Item item=new Item(2L,"Clean Code",null,ItemCategory.BOOK,new BigDecimal("2.50"),true);
        when(items.create(any())).thenReturn(item);when(items.findAll()).thenReturn(List.of(item));
        when(items.findById(2L)).thenReturn(item);when(items.update(eq(2L),any())).thenReturn(item);
        String body="{\"title\":\"Clean Code\",\"category\":\"BOOK\",\"dailyRate\":2.50}";
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated()).andExpect(jsonPath("$.category").value("BOOK"));
        mvc.perform(get("/api/v1/items")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/items/2")).andExpect(status().isOk());
        mvc.perform(put("/api/v1/items/2").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/items/2")).andExpect(status().isNoContent());
    }
    @Test void rentalEndpointsCreateListGetAndReturn() throws Exception {
        Rental rental=new Rental(3L,1L,2L,LocalDate.of(2026,11,20),LocalDate.of(2026,11,23),null,RentalStatus.ACTIVE,new BigDecimal("7.50"));
        when(rentals.create(any())).thenReturn(rental);when(rentals.findById(3L)).thenReturn(rental);
        when(rentals.findAll()).thenReturn(List.of(rental));
        Rental returned = new Rental(3L, 1L, 2L, rental.getStartDate(), rental.getDueDate(),
                LocalDateTime.now(), RentalStatus.RETURNED, rental.getTotalCost());
        when(rentals.returnRental(3L)).thenReturn(returned);
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":1,\"itemId\":2,\"startDate\":\"2026-11-20\",\"dueDate\":\"2026-11-23\"}"))
                .andExpect(status().isCreated()).andExpect(header().string("Location","/api/v1/rentals/3"));
        mvc.perform(get("/api/v1/rentals")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/rentals/3")).andExpect(status().isOk());
        mvc.perform(patch("/api/v1/rentals/3/return")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RETURNED"))
                .andExpect(jsonPath("$.returnedAt").exists());
    }
    @Test void validationAndMalformedJsonReturnConsistent400() throws Exception {
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.path").value("/api/v1/users")).andExpect(jsonPath("$.timestamp").exists());
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\",\"category\":\"BOOK\",\"dailyRate\":-1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Invalid request values or JSON"));
        verifyNoInteractions(users,items);
    }
    @Test void mapsMissingResourcesAndConflicts() throws Exception {
        when(users.findById(99L)).thenThrow(new RecordNotFoundException("User not found"));
        doThrow(new RentalNotActiveException("Rental history exists")).when(items).delete(2L);
        when(rentals.returnRental(3L)).thenThrow(new RentalNotActiveException("Rental is not active"));
        mvc.perform(get("/api/v1/users/99")).andExpect(status().isNotFound()).andExpect(jsonPath("$.message").value("User not found"));
        mvc.perform(delete("/api/v1/items/2")).andExpect(status().isConflict());
        mvc.perform(patch("/api/v1/rentals/3/return")).andExpect(status().isConflict());
    }

    @Test void rejectsInvalidEnumsIdsMissingFieldsAndMoneyPrecision() throws Exception {
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"category\":\"UNKNOWN\",\"dailyRate\":1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"category\":\"BOOK\",\"dailyRate\":1.001}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":-1,\"itemId\":2,\"startDate\":\"2026-11-20\",\"dueDate\":\"2026-11-21\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/users/not-a-number")).andExpect(status().isBadRequest());
        verifyNoInteractions(users, items, rentals);
    }

    @Test void sqlConstraintErrorsDoNotExposeSqlOrCredentials() throws Exception {
        when(users.create(any())).thenThrow(new org.springframework.dao.DuplicateKeyException("secret SQL details"));
        doThrow(new org.springframework.dao.DataIntegrityViolationException("secret FK details"))
                .when(users).delete(1L);
        mvc.perform(post("/api/v1/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Alice\",\"email\":\"alice@example.com\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Operation conflicts with existing data or rental history"));
        mvc.perform(delete("/api/v1/users/1")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Operation conflicts with existing data or rental history"));
    }

    @Test void wrongVerbAndContentTypeHavePredictableErrors() throws Exception {
        mvc.perform(delete("/api/v1/rentals/3")).andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(post("/api/v1/users").contentType(MediaType.TEXT_PLAIN).content("Alice"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test void unexpectedFailureHasSafeErrorBody() throws Exception {
        when(users.findAll()).thenThrow(new IllegalStateException("database password secret"));
        mvc.perform(get("/api/v1/users")).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred"))
                .andExpect(jsonPath("$.path").value("/api/v1/users"));
    }
}
