package com.zaphire2.userservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaphire2.userservice.config.SecurityConfig;
import com.zaphire2.userservice.dto.AuthResponse;
import com.zaphire2.userservice.dto.LoginRequest;
import com.zaphire2.userservice.dto.RegisterRequest;
import com.zaphire2.userservice.enums.Role;
import com.zaphire2.userservice.exception.DuplicateEmailException;
import com.zaphire2.userservice.exception.GlobalExceptionHandler;
import com.zaphire2.userservice.exception.InvalidCredentialsException;
import com.zaphire2.userservice.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    private AuthResponse mockResponse;
    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        mockResponse = new AuthResponse(
                "mockToken",
                "diya@gmail.com",
                "JOB_SEEKER",
                "Diya",
                null,
                "Success");

        registerRequest = new RegisterRequest();
        registerRequest.setName("Diya");
        registerRequest.setEmail("diya@gmail.com");
        registerRequest.setPassword("password123");
        registerRequest.setRole(Role.JOB_SEEKER);

        loginRequest = new LoginRequest();
        loginRequest.setEmail("diya@gmail.com");
        loginRequest.setPassword("password123");
    }

    @Test
    void register_Returns200_WhenSuccess() throws Exception {
        when(userService.register(any()))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(registerRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mockToken"))
                .andExpect(jsonPath("$.email")
                        .value("diya@gmail.com"))
                .andExpect(jsonPath("$.role").value("JOB_SEEKER"));
    }

    @Test
    void register_Returns409_WhenDuplicateEmail() throws Exception {
        when(userService.register(any()))
                .thenThrow(new DuplicateEmailException(
                        "Email already registered"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(registerRequest)))
                .andExpect(status().isConflict());
    }

    @Test
    void register_Returns400_WhenInvalidRequest() throws Exception {
        RegisterRequest invalid = new RegisterRequest();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void login_Returns200_WhenSuccess() throws Exception {
        when(userService.login(any()))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("mockToken"))
                .andExpect(jsonPath("$.email")
                        .value("diya@gmail.com"));
    }

    @Test
    void login_Returns401_WhenInvalidCredentials() throws Exception {
        when(userService.login(any()))
                .thenThrow(new InvalidCredentialsException(
                        "Invalid credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(loginRequest)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_Returns400_WhenInvalidRequest() throws Exception {
        LoginRequest invalid = new LoginRequest();

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }
}
