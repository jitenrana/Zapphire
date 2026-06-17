package com.zaphire2.notificationservice.service.impl;

import com.zaphire2.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${app.name:ZapHire}")
    private String appName;

    @Override
    @Async
    public void sendApplicationReceived(String toEmail,
                                        String applicantName,
                                        String jobTitle,
                                        Long applicationId) {
        log.info("Sending application received email to: {}",
                toEmail);
        try {
            String subject = appName + " — Application Received: "
                    + jobTitle;
            String body = buildApplicationReceivedHtml(
                    applicantName, jobTitle, applicationId);
            sendEmail(toEmail, subject, body);
            log.info("Application received email sent to: {}",
                    toEmail);
        } catch (Exception e) {
            log.error("Failed to send application received email " +
                    "to {}: {}", toEmail, e.getMessage());
        }
    }

    @Override
    @Async
    public void sendStatusUpdate(String toEmail,
                                 String applicantName,
                                 String jobTitle,
                                 String status,
                                 String adminRemarks,
                                 Long applicationId) {
        log.info("Sending status update email to: {} status: {}",
                toEmail, status);
        try {
            String subject = appName + " — Application Update: "
                    + formatStatus(status) + " for " + jobTitle;
            String body = buildStatusUpdateHtml(
                    applicantName, jobTitle, status,
                    adminRemarks, applicationId);
            sendEmail(toEmail, subject, body);
            log.info("Status update email sent to: {} for status: {}",
                    toEmail, status);
        } catch (Exception e) {
            log.error("Failed to send status update email to {}: {}",
                    toEmail, e.getMessage());
        }
    }

    @Override
    @Async
    public void sendWelcomeEmail(String toEmail,
                                 String name,
                                 String role,
                                 String companyName) {
        try {
            String subject = appName + " — Welcome to the platform";
            String body = buildWelcomeHtml(
                    name, role, companyName);
            sendEmail(toEmail, subject, body);
        } catch (Exception e) {
            log.error("Failed to send welcome email to {}: {}",
                    toEmail, e.getMessage());
        }
    }

    @Override
    @Async
    public void sendInterviewScheduled(String toEmail,
                                       String applicantName,
                                       String jobTitle,
                                       String companyName,
                                       String interviewTitle,
                                       String interviewType,
                                       String interviewerName,
                                       String scheduledAt,
                                       Integer durationMinutes,
                                       String meetingLink,
                                       String location) {
        try {
            String subject = appName + " — Interview Scheduled for "
                    + jobTitle;
            String body = buildInterviewScheduledHtml(
                    applicantName,
                    jobTitle,
                    companyName,
                    interviewTitle,
                    interviewType,
                    interviewerName,
                    scheduledAt,
                    durationMinutes,
                    meetingLink,
                    location);
            sendEmail(toEmail, subject, body);
        } catch (Exception e) {
            log.error("Failed to send interview email to {}: {}",
                    toEmail, e.getMessage());
        }
    }

    @Override
    @Async
    public void sendJobClosedNotification(String toEmail,
                                          String applicantName,
                                          String jobTitle) {
        log.info("Sending job closed email to: {}", toEmail);
        try {
            String subject = appName + " — Job Closed: " + jobTitle;
            String body = buildJobClosedHtml(applicantName, jobTitle);
            sendEmail(toEmail, subject, body);
            log.info("Job closed email sent to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send job closed email to {}: {}",
                    toEmail, e.getMessage());
        }
    }

    private void sendEmail(String to, String subject,
                           String htmlBody) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                message, true, "UTF-8");
        helper.setFrom(fromEmail);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(htmlBody, true);
        mailSender.send(message);
        log.info("Email sent to: {} subject: {}", to, subject);
    }

    private String buildApplicationReceivedHtml(
            String name, String jobTitle, Long applicationId) {
        return "<!DOCTYPE html>" +
                "<html><body style='font-family:Arial,sans-serif;" +
                "max-width:600px;margin:0 auto;padding:20px'>" +
                "<div style='background:#6C3ED4;padding:20px;" +
                "border-radius:8px;text-align:center'>" +
                "<h1 style='color:white;margin:0'>ZapHire</h1></div>" +
                "<div style='padding:30px;background:#f9f9f9;" +
                "border-radius:8px;margin-top:20px'>" +
                "<h2 style='color:#333'>Application Received! 🎉</h2>" +
                "<p style='color:#555'>Dear <b>" + name + "</b>,</p>" +
                "<p style='color:#555'>Your application for " +
                "<b>" + jobTitle + "</b> has been successfully " +
                "submitted.</p>" +
                "<div style='background:#fff;padding:15px;" +
                "border-left:4px solid #6C3ED4;margin:20px 0'>" +
                "<p style='margin:0;color:#555'>Application ID: " +
                "<b>#" + applicationId + "</b></p></div>" +
                "<p style='color:#555'>Our team will review your " +
                "application and get back to you soon.</p>" +
                "<p style='color:#888;font-size:12px;margin-top:30px'>" +
                "Best regards,<br><b>ZapHire Team</b></p>" +
                "</div></body></html>";
    }

    private String buildWelcomeHtml(String name,
                                    String role,
                                    String companyName) {
        String roleLine = "RECRUITER".equals(role)
                ? "You can now publish roles, review applications, and manage your hiring pipeline for "
                + companyName + "."
                : "You can now explore open jobs, save roles, and track your applications in one place.";

        return "<!DOCTYPE html>" +
                "<html><body style='font-family:Arial,sans-serif;" +
                "max-width:600px;margin:0 auto;padding:20px'>" +
                "<div style='background:#1C4E80;padding:20px;" +
                "border-radius:8px;text-align:center'>" +
                "<h1 style='color:white;margin:0'>ZapHire</h1></div>" +
                "<div style='padding:30px;background:#f7fbff;" +
                "border-radius:8px;margin-top:20px'>" +
                "<h2 style='color:#123'>Welcome aboard</h2>" +
                "<p style='color:#455'>Hi <b>" + name + "</b>,</p>" +
                "<p style='color:#455'>" + roleLine + "</p>" +
                "<p style='color:#455'>We are glad to have you on the platform.</p>" +
                "<p style='color:#888;font-size:12px;margin-top:30px'>" +
                "Best regards,<br><b>ZapHire Team</b></p>" +
                "</div></body></html>";
    }

    private String buildInterviewScheduledHtml(
            String applicantName,
            String jobTitle,
            String companyName,
            String interviewTitle,
            String interviewType,
            String interviewerName,
            String scheduledAt,
            Integer durationMinutes,
            String meetingLink,
            String location) {
        return "<!DOCTYPE html>" +
                "<html><body style='font-family:Arial,sans-serif;" +
                "max-width:600px;margin:0 auto;padding:20px'>" +
                "<div style='background:#1C4E80;padding:20px;" +
                "border-radius:8px;text-align:center'>" +
                "<h1 style='color:white;margin:0'>ZapHire</h1></div>" +
                "<div style='padding:30px;background:#f7fbff;" +
                "border-radius:8px;margin-top:20px'>" +
                "<h2 style='color:#123'>Interview Scheduled</h2>" +
                "<p style='color:#455'>Hi <b>" + applicantName + "</b>,</p>" +
                "<p style='color:#455'>Your next step for <b>" + jobTitle +
                "</b> at <b>" + companyName + "</b> has been scheduled.</p>" +
                "<ul style='color:#455;line-height:1.8'>" +
                "<li><b>Interview:</b> " + interviewTitle + "</li>" +
                "<li><b>Format:</b> " + interviewType + "</li>" +
                "<li><b>Interviewer:</b> " + interviewerName + "</li>" +
                "<li><b>When:</b> " + scheduledAt + "</li>" +
                "<li><b>Duration:</b> " + durationMinutes + " minutes</li>" +
                (meetingLink != null && !meetingLink.isEmpty()
                        ? "<li><b>Meeting link:</b> " + meetingLink + "</li>"
                        : "") +
                (location != null && !location.isEmpty()
                        ? "<li><b>Location:</b> " + location + "</li>"
                        : "") +
                "</ul>" +
                "<p style='color:#455'>Please review the details and prepare accordingly.</p>" +
                "<p style='color:#888;font-size:12px;margin-top:30px'>" +
                "Best regards,<br><b>ZapHire Team</b></p>" +
                "</div></body></html>";
    }

    private String buildStatusUpdateHtml(
            String name, String jobTitle, String status,
            String remarks, Long applicationId) {

        String statusColor = getStatusColor(status);
        String statusEmoji = getStatusEmoji(status);
        String statusMessage = getStatusMessage(status);

        return "<!DOCTYPE html>" +
                "<html><body style='font-family:Arial,sans-serif;" +
                "max-width:600px;margin:0 auto;padding:20px'>" +
                "<div style='background:#6C3ED4;padding:20px;" +
                "border-radius:8px;text-align:center'>" +
                "<h1 style='color:white;margin:0'>ZapHire</h1></div>" +
                "<div style='padding:30px;background:#f9f9f9;" +
                "border-radius:8px;margin-top:20px'>" +
                "<h2 style='color:#333'>Application Update " +
                statusEmoji + "</h2>" +
                "<p style='color:#555'>Dear <b>" + name + "</b>,</p>" +
                "<p style='color:#555'>Your application for " +
                "<b>" + jobTitle + "</b> has been updated.</p>" +
                "<div style='background:" + statusColor + ";" +
                "padding:15px;border-radius:8px;margin:20px 0;" +
                "text-align:center'>" +
                "<h3 style='color:white;margin:0'>" +
                formatStatus(status) + "</h3></div>" +
                "<p style='color:#555'>" + statusMessage + "</p>" +
                (remarks != null && !remarks.isEmpty()
                        ? "<div style='background:#fff;padding:15px;" +
                        "border-left:4px solid #6C3ED4;margin:20px 0'>" +
                        "<p style='margin:0;color:#555'>" +
                        "<b>Recruiter Notes:</b> " + remarks +
                        "</p></div>"
                        : "") +
                "<p style='color:#555'>Application ID: " +
                "<b>#" + applicationId + "</b></p>" +
                "<p style='color:#888;font-size:12px;margin-top:30px'>" +
                "Best regards,<br><b>ZapHire Team</b></p>" +
                "</div></body></html>";
    }

    private String buildJobClosedHtml(String name, String jobTitle) {
        return "<!DOCTYPE html>" +
                "<html><body style='font-family:Arial,sans-serif;" +
                "max-width:600px;margin:0 auto;padding:20px'>" +
                "<div style='background:#6C3ED4;padding:20px;" +
                "border-radius:8px;text-align:center'>" +
                "<h1 style='color:white;margin:0'>ZapHire</h1></div>" +
                "<div style='padding:30px;background:#f9f9f9;" +
                "border-radius:8px;margin-top:20px'>" +
                "<h2 style='color:#333'>Job Posting Closed</h2>" +
                "<p style='color:#555'>Dear <b>" + name + "</b>,</p>" +
                "<p style='color:#555'>The position <b>" + jobTitle +
                "</b> has been closed by the hiring team.</p>" +
                "<p style='color:#555'>Thank you for your interest. " +
                "Please explore other opportunities on ZapHire.</p>" +
                "<p style='color:#888;font-size:12px;margin-top:30px'>" +
                "Best regards,<br><b>ZapHire Team</b></p>" +
                "</div></body></html>";
    }

    private String formatStatus(String status) {
        return switch (status) {
            case "APPLIED" -> "Application Received";
            case "UNDER_REVIEW" -> "Under Review";
            case "SHORTLISTED" -> "Shortlisted";
            case "REJECTED" -> "Not Selected";
            case "HIRED" -> "Congratulations — Hired!";
            default -> status;
        };
    }

    private String getStatusColor(String status) {
        return switch (status) {
            case "SHORTLISTED" -> "#28a745";
            case "HIRED" -> "#6C3ED4";
            case "REJECTED" -> "#dc3545";
            case "UNDER_REVIEW" -> "#ffc107";
            default -> "#6C3ED4";
        };
    }

    private String getStatusEmoji(String status) {
        return switch (status) {
            case "SHORTLISTED" -> "✅";
            case "HIRED" -> "🎉";
            case "REJECTED" -> "❌";
            case "UNDER_REVIEW" -> "🔍";
            default -> "📧";
        };
    }

    private String getStatusMessage(String status) {
        return switch (status) {
            case "UNDER_REVIEW" ->
                    "Your application is currently being reviewed " +
                            "by our hiring team. We will update you soon.";
            case "SHORTLISTED" ->
                    "Great news! You have been shortlisted for this " +
                            "position. Our team will contact you for the " +
                            "next steps.";
            case "REJECTED" ->
                    "Thank you for your interest. Unfortunately, " +
                            "we will not be moving forward with your " +
                            "application at this time. We encourage you " +
                            "to apply for future openings.";
            case "HIRED" ->
                    "Congratulations! We are thrilled to offer you " +
                            "this position. Our HR team will contact you " +
                            "shortly with further details.";
            default ->
                    "Your application status has been updated.";
        };
    }
}
