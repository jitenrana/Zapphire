package com.zaphire2.applicationservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class InterviewRequest {
    @NotBlank(message = "Interview title is required")
    private String interviewTitle;

    @NotBlank(message = "Interview type is required")
    private String interviewType;

    @NotBlank(message = "Interviewer name is required")
    private String interviewerName;

    @NotBlank(message = "Interviewer email is required")
    private String interviewerEmail;

    @NotNull(message = "Schedule time is required")
    private LocalDateTime scheduledAt;

    @NotNull(message = "Duration is required")
    @Min(value = 15, message = "Duration should be at least 15 minutes")
    private Integer durationMinutes;

    private String meetingLink;
    private String location;
    private String notes;
}
