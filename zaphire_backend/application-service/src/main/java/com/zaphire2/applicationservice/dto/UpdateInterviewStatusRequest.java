package com.zaphire2.applicationservice.dto;

import com.zaphire2.applicationservice.enums.InterviewStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateInterviewStatusRequest {
    @NotNull(message = "Interview status is required")
    private InterviewStatus status;

    private String notes;
}
