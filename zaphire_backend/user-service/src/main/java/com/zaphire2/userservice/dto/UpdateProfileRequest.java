package com.zaphire2.userservice.dto;

import lombok.Data;

@Data
public class UpdateProfileRequest {
    private String name;
    private String companyName;
    private String phoneNumber;
    private String title;
    private String city;
    private String bio;
    private String skills;
    private Integer yearsOfExperience;
}
