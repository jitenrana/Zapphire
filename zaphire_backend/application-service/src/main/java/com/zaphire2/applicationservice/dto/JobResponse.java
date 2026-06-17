package com.zaphire2.applicationservice.dto;

import lombok.Data;

@Data
public class JobResponse {
    private Long id;
    private String title;
    private String companyName;
    private String postedBy;
    private String requiredSkills;
    private String preferredSkills;
    private Integer experienceRequired;
    private String employmentType;
    private String workMode;
    private String status;
    private String location;
    private String department;
}
