package com.zaphire2.userservice.controller;

import com.zaphire2.userservice.dto.UserProfileResponse;
import com.zaphire2.userservice.dto.UserResponse;
import com.zaphire2.userservice.dto.UpdateProfileRequest;
import com.zaphire2.userservice.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class UserController implements UserApi {

    private final UserService userService;

    @Override
    public ResponseEntity<?> getAllUsers(
            String role,
            int page,
            int size) {

        log.info("GET /api/users by role: {} page: {} size: {}",
                role, page, size);

        Page<UserResponse> users =
                userService.getAllUsers(role, page, size);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Users fetched successfully",
                "data", users));
    }

    @Override
    public ResponseEntity<UserProfileResponse> getMyProfile(
            String email,
            String role) {

        log.info("GET /api/users/me — user: {}", email);

        UserProfileResponse profile = userService.getProfile(email);

        return ResponseEntity.ok(profile);
    }

    @Override
    public ResponseEntity<UserProfileResponse> updateMyProfile(
            String email,
            UpdateProfileRequest request) {
        log.info("PATCH /api/users/me — user: {}", email);
        return ResponseEntity.ok(
                userService.updateProfile(email, request));
    }


    @Override
    public ResponseEntity<?> deleteUser(
            String email,
            String role) {

        log.info("DELETE /api/users/{} by role: {}",
                email, role);

        userService.deleteUser(email, role);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "User deleted successfully " +
                        "and applications cascade deleted"));
    }
}
