package com.zaphire2.jobservice.dto;

import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.WorkMode;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class JobPostingRequest {

    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Summary is required")
    private String summary;

    @NotBlank(message = "Description is required")
    private String description;

    @NotBlank(message = "Company name is required")
    private String companyName;

    @NotBlank(message = "Location is required")
    private String location;

    @NotBlank(message = "Department is required")
    private String department;

    @NotBlank(message = "Required skills are required")
    private String requiredSkills;

    private String preferredSkills;

    @NotNull(message = "Experience required is mandatory")
    @Min(value = 0, message = "Experience cannot be negative")
    private Integer experienceRequired;

    @NotNull(message = "Employment type is required")
    private EmploymentType employmentType;

    @NotNull(message = "Work mode is required")
    private WorkMode workMode;

    @Min(value = 1, message = "There must be at least one opening")
    private Integer openings;

    private Double minSalary;

    private Double maxSalary;

    private LocalDateTime applicationDeadline;

    private String benefits;

    private String interviewProcess;

    private JobStatus status;
}
