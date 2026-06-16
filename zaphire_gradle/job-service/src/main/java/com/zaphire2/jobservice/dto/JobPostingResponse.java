package com.zaphire2.jobservice.dto;

import com.zaphire2.jobservice.enums.JobStatus;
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
    private String description;
    private String location;
    private String department;
    private String requiredSkills;
    private Integer experienceRequired;
    private JobStatus status;
    private String postedBy;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
}