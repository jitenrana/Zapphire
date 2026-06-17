package com.zaphire2.jobservice.dto;

import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.WorkMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobPostingResponse {

    private Long id;
    private String title;
    private String summary;
    private String description;
    private String companyName;
    private String location;
    private String department;
    private String requiredSkills;
    private String preferredSkills;
    private Integer experienceRequired;
    private EmploymentType employmentType;
    private WorkMode workMode;
    private Double minSalary;
    private Double maxSalary;
    private Integer openings;
    private LocalDateTime applicationDeadline;
    private String benefits;
    private String interviewProcess;
    private JobStatus status;
    private String postedBy;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime closedAt;
}
