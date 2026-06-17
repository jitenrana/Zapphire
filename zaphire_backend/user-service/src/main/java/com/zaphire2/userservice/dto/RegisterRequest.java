package com.zaphire2.userservice.dto;

import com.zaphire2.userservice.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Name is required")
    private String name;

    @Email(message = "Invalid email")
    @NotBlank(message = "Email is required")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    private Role role;

    // Only required when registering as ADMIN
    private String adminSecretKey;

    private String companyName;

    private String phoneNumber;

    private String title;

    private String city;

    private String skills;

    private Integer yearsOfExperience;
}
