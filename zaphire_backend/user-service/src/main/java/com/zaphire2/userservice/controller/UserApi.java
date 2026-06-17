package com.zaphire2.userservice.controller;

import com.zaphire2.userservice.dto.UserProfileResponse;
import com.zaphire2.userservice.dto.UpdateProfileRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/users")
@Tag(name = "User Management API", description = "Admin user management APIs")
public interface UserApi {

    @GetMapping
    @Operation(summary = "Get all users — Admin only")
    ResponseEntity<?> getAllUsers(
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/me")
    @Operation(summary = "Get current logged-in user profile")
    ResponseEntity<UserProfileResponse> getMyProfile(
            @RequestHeader("X-Auth-User") String email,
            @RequestHeader("X-Auth-Role") String role);

    @PatchMapping("/me")
    @Operation(summary = "Update current logged-in user profile")
    ResponseEntity<UserProfileResponse> updateMyProfile(
            @RequestHeader("X-Auth-User") String email,
            @RequestBody UpdateProfileRequest request);

    @DeleteMapping("/{email}")
    @Operation(summary = "Delete user — Admin only")
    ResponseEntity<?> deleteUser(
            @PathVariable String email,
            @RequestHeader("X-Auth-Role") String role);
}
