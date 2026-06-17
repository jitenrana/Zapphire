package com.zaphire2.applicationservice.dto;

import com.zaphire2.applicationservice.enums.ApplicationStatus;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationResponse {
    private Long id;
    private Long jobId;
    private String jobTitle;
    private String companyName;
    private String recruiterEmail;
    private String applicantEmail;
    private String applicantName;
    private String mobileNumber;
    private String address;
    private String city;
    private String linkedinUrl;
    private Integer totalExperience;
    private String skills;
    private String currentCompany;
    private String currentDesignation;
    private Double currentCTC;
    private Double expectedCTC;
    private String noticePeriod;
    private String resumeUrl;
    private String resumeFileName;
    private String coverLetter;
    private ApplicationStatus status;
    private String adminRemarks;
    private Double screeningScore;
    private LocalDateTime lastStageChangedAt;
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;
}
