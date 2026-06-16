package com.zaphire2.screeningservice.dto;

import lombok.Data;

@Data
public class ApplicationResponse {
    private Long id;
    private Long jobId;
    private String jobTitle;
    private String applicantEmail;
    private String applicantName;
    private String resumeUrl;
    private String resumeFileName;
    private String status;
    private Integer totalExperience;
    private String skills;
}