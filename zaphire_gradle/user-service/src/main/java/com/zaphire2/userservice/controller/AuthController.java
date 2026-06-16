package com.zaphire2.userservice.controller;

import com.zaphire2.userservice.dto.AuthResponse;
import com.zaphire2.userservice.dto.LoginRequest;
import com.zaphire2.userservice.dto.RegisterRequest;
import com.zaphire2.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class AuthController implements AuthApi {

    private final UserService userService;

    @Override
    public ResponseEntity<AuthResponse> register(RegisterRequest request) {
        return ResponseEntity.ok(userService.register(request));
    }

    @Override
    public ResponseEntity<AuthResponse> login(LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }
}