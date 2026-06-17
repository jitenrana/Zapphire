package com.zaphire2.applicationservice.dto;

import com.zaphire2.applicationservice.enums.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateStatusRequest {

    @NotNull(message = "Status is required")
    private ApplicationStatus status;

    private String adminRemarks;

    private Double screeningScore;
}
