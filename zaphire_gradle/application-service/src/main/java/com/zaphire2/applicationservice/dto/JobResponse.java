package com.zaphire2.applicationservice.dto;

import lombok.Data;

@Data
public class JobResponse {
    private Long id;
    private String title;
    private String status;
    private String location;
    private String department;
}