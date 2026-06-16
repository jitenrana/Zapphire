package com.zaphire2.userservice.controller;

import com.zaphire2.userservice.dto.AuthResponse;
import com.zaphire2.userservice.dto.LoginRequest;
import com.zaphire2.userservice.dto.RegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RequestMapping("/api/auth")
@Tag(name = "Auth API", description = "APIs for authentication")
public interface AuthApi {

    @PostMapping("/register")
    @Operation(summary = "Register a new user")
    ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request);

    @PostMapping("/login")
    @Operation(summary = "Login user")
    ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request);
}
