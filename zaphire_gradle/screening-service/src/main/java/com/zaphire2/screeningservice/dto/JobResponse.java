package com.zaphire2.screeningservice.dto;

import lombok.Data;

@Data
public class JobResponse {
    private Long id;
    private String title;
    private String requiredSkills;
    private Integer experienceRequired;
    private String status;
    private String department;
    private String location;
}