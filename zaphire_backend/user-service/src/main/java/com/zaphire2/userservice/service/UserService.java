package com.zaphire2.userservice.service;

import com.zaphire2.userservice.dto.AuthResponse;
import com.zaphire2.userservice.dto.LoginRequest;
import com.zaphire2.userservice.dto.RegisterRequest;
import com.zaphire2.userservice.dto.UpdateProfileRequest;
import com.zaphire2.userservice.dto.UserProfileResponse;
import com.zaphire2.userservice.dto.UserResponse;
import org.springframework.data.domain.Page;

public interface UserService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    Page<UserResponse> getAllUsers(String role, int page, int size);
    void deleteUser(String email, String role);
    UserProfileResponse getProfile(String email);
    UserProfileResponse updateProfile(String email,
                                      UpdateProfileRequest request);
}
