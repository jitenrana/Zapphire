package com.zaphire2.applicationservice.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class ApplyRequest {

    @NotNull(message = "Job ID is required")
    private Long jobId;

    @NotBlank(message = "Name is required")
    private String applicantName;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^[6-9]\\d{9}$", message = "Invalid mobile number")
    private String mobileNumber;

    private String address;

    private String city;

    private String linkedinUrl;

    @NotNull(message = "Total experience is required")
    @Min(value = 0, message = "Experience cannot be negative")
    private Integer totalExperience;

    @NotBlank(message = "Skills are required")
    private String skills;

    private String currentCompany;

    private String currentDesignation;

    private Double currentCTC;

    private Double expectedCTC;

    private String noticePeriod;

    private String coverLetter;
}