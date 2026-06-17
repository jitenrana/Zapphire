package com.zaphire2.notificationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InterviewScheduledEvent implements Serializable {
    private Long applicationId;
    private String applicantEmail;
    private String applicantName;
    private String jobTitle;
    private String companyName;
    private String interviewTitle;
    private String interviewType;
    private String interviewerName;
    private LocalDateTime scheduledAt;
    private Integer durationMinutes;
    private String meetingLink;
    private String location;
}
