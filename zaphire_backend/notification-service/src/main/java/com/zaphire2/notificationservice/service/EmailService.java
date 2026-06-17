package com.zaphire2.notificationservice.service;

public interface EmailService {
    void sendApplicationReceived(String toEmail, String applicantName, String jobTitle, Long applicationId);
    void sendStatusUpdate(String toEmail, String applicantName, String jobTitle, String status, String adminRemarks, Long applicationId);
    void sendWelcomeEmail(String toEmail, String name, String role, String companyName);
    void sendInterviewScheduled(String toEmail, String applicantName, String jobTitle, String companyName, String interviewTitle, String interviewType, String interviewerName, String scheduledAt, Integer durationMinutes, String meetingLink, String location);
    void sendJobClosedNotification(String toEmail, String applicantName, String jobTitle);
}
