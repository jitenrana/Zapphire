package com.zaphire2.notificationservice.service;

public interface EmailService {
    void sendApplicationReceived(String toEmail, String applicantName, String jobTitle, Long applicationId);
    void sendStatusUpdate(String toEmail, String applicantName, String jobTitle, String status, String adminRemarks, Long applicationId);
    void sendJobClosedNotification(String toEmail, String applicantName, String jobTitle);
}