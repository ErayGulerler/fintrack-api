package com.fintrack.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintrack.dto.request.LoginRequest;
import com.fintrack.dto.request.RegisterRequest;
import com.fintrack.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests that spin up the full Spring context with H2 in-memory db.
 * These test the whole flow: controller -> service -> repository -> db.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;

    @BeforeEach
    void cleanDb() {
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/auth/register - returns 201 with token")
    void register_success() throws Exception {
        RegisterRequest req = new RegisterRequest("jankowalski", "jan@test.pl", "haslo12345");
        req.setFirstName("Jan");
        req.setLastName("Kowalski");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.username").value("jankowalski"))
                .andExpect(jsonPath("$.type").value("Bearer"));
    }

    @Test
    @DisplayName("POST /api/auth/register - duplicate username returns 409")
    void register_duplicateUsername() throws Exception {
        // register first user
        RegisterRequest first = new RegisterRequest("jankowalski", "jan@test.pl", "haslo12345");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(first)));

        // try same username, different email
        RegisterRequest duplicate = new RegisterRequest("jankowalski", "inny@test.pl", "haslo12345");
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /api/auth/register - bad email returns 400 with field errors")
    void register_invalidEmail() throws Exception {
        RegisterRequest bad = new RegisterRequest("jankowalski", "nie-email", "haslo12345");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").exists());
    }

    @Test
    @DisplayName("POST /api/auth/login - valid creds return token")
    void login_success() throws Exception {
        // register first
        RegisterRequest reg = new RegisterRequest("jankowalski", "jan@test.pl", "haslo12345");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)));

        // login
        LoginRequest login = new LoginRequest("jankowalski", "haslo12345");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/auth/login - wrong password returns error")
    void login_wrongPassword() throws Exception {
        // register
        RegisterRequest reg = new RegisterRequest("jankowalski", "jan@test.pl", "haslo12345");
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(reg)));

        // login with wrong pw
        LoginRequest bad = new LoginRequest("jankowalski", "zleHaslo");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(bad)))
                .andExpect(status().isInternalServerError());
        // ^ this returns 500 because BadCredentialsException gets caught by generic handler
        // TODO: add dedicated handler for AuthenticationException to return 401
    }
}
