package com.zaphire2.applicationservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationActivityResponse {
    private Long id;
    private String title;
    private String description;
    private String actorEmail;
    private String actorRole;
    private LocalDateTime createdAt;
}
