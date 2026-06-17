package com.zaphire2.notificationservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApplicationStatusEvent implements Serializable {
    private Long applicationId;
    private String applicantEmail;
    private String applicantName;
    private String jobTitle;
    private String companyName;
    private String status;
    private String adminRemarks;
}
