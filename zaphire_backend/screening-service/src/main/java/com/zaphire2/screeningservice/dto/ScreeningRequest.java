package com.zaphire2.screeningservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ScreeningRequest {

    @NotNull(message = "Application ID is required")
    private Long applicationId;

    @NotNull(message = "Job ID is required")
    private Long jobId;

    @NotBlank(message = "Applicant email is required")
    private String applicantEmail;

    @NotBlank(message = "Applicant name is required")
    private String applicantName;

    @NotBlank(message = "Resume URL is required")
    private String resumeUrl;

    @NotBlank(message = "Resume file name is required")
    private String resumeFileName;

    @NotBlank(message = "Required skills are required")
    private String requiredSkills;

    @NotNull(message = "Required experience is required")
    private Integer requiredExperience;
}