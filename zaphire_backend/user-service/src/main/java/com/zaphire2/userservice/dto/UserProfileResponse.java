package com.zaphire2.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {
    private Long id;
    private String name;
    private String email;
    private String role;
    private String companyName;
    private String phoneNumber;
    private String title;
    private String city;
    private String bio;
    private String skills;
    private Integer yearsOfExperience;
    private Boolean profileCompleted;
}
