package com.timeslot.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.timeslot.dto.response.PageResponse;
import com.timeslot.dto.response.UserResponse;
import com.timeslot.exception.BusinessException;
import com.timeslot.exception.GlobalExceptionHandler;
import com.timeslot.exception.ResourceNotFoundException;
import com.timeslot.service.UserService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UserController.class)
@Import(GlobalExceptionHandler.class)
class UserControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean  UserService userService;

    private static final UUID USER_ID     = UUID.randomUUID();
    private static final UUID CALENDAR_ID = UUID.randomUUID();

    private UserResponse sampleUser() {
        return new UserResponse(USER_ID, "syam@example.com", "Syam Sundera", CALENDAR_ID, Instant.now());
    }

    @Test
    @DisplayName("POST /users → 201 with created user")
    void createUser_returnsCreated() throws Exception {
        when(userService.createUser(any())).thenReturn(sampleUser());

        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"syam@example.com","name":"Syam Sundera"}
                        """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value("syam@example.com"))
            .andExpect(jsonPath("$.name").value("Syam Sundera"))
            .andExpect(jsonPath("$.id").exists())
            .andExpect(jsonPath("$.calendarId").exists());
    }

    @Test
    @DisplayName("POST /users → 400 when name is blank")
    void createUser_blankName_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"syam@example.com","name":""}
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    @DisplayName("POST /users → 400 when email format is invalid")
    void createUser_invalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"not-an-email","name":"Syam Sundera"}
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.email").exists());
    }

    @Test
    @DisplayName("POST /users → 400 when email local part has fewer than 3 characters")
    void createUser_shortEmailLocalPart_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"sy@example.com","name":"Syam Sundera"}
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.email").value("email local part must be at least 3 characters"));
    }

    @Test
    @DisplayName("POST /users → 409 when email already registered")
    void createUser_duplicate_returns409() throws Exception {
        when(userService.createUser(any()))
            .thenThrow(new BusinessException("User already exists with email: syam@example.com"));

        mockMvc.perform(post("/api/v1/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email":"syam@example.com","name":"Syam Sundera"}
                        """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("User already exists with email: syam@example.com"));
    }

    @Test
    @DisplayName("GET /users/{id} → 200 with user details")
    void getUser_returns200() throws Exception {
        when(userService.getUser(USER_ID)).thenReturn(sampleUser());

        mockMvc.perform(get("/api/v1/users/{id}", USER_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(USER_ID.toString()))
            .andExpect(jsonPath("$.email").value("syam@example.com"));
    }

    @Test
    @DisplayName("GET /users/{id} → 404 when user does not exist")
    void getUser_notFound_returns404() throws Exception {
        when(userService.getUser(USER_ID))
            .thenThrow(new ResourceNotFoundException("User", USER_ID));

        mockMvc.perform(get("/api/v1/users/{id}", USER_ID))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("User not found with id: " + USER_ID));
    }

    @Test
    @DisplayName("GET /users → 200 with paginated list")
    void listUsers_returns200() throws Exception {
        var page = new PageImpl<>(List.of(sampleUser()));
        when(userService.listUsers(any())).thenReturn(page);

        mockMvc.perform(get("/api/v1/users").param("page", "0").param("size", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content").isArray())
            .andExpect(jsonPath("$.content[0].email").value("syam@example.com"))
            .andExpect(jsonPath("$.totalElements").value(1));
    }
}
