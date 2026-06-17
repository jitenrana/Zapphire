package com.zaphire2.notificationservice.listener;

import com.zaphire2.notificationservice.config.RabbitMQConfig;
import com.zaphire2.notificationservice.event.ApplicationStatusEvent;
import com.zaphire2.notificationservice.event.InterviewScheduledEvent;
import com.zaphire2.notificationservice.event.UserRegisteredEvent;
import com.zaphire2.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final EmailService emailService;

    @RabbitListener(queues = RabbitMQConfig.STATUS_QUEUE)
    public void handleApplicationStatusEvent(
            ApplicationStatusEvent event) {
        log.info("Received notification event — " +
                        "applicationId: {}, status: {}, email: {}",
                event.getApplicationId(),
                event.getStatus(),
                event.getApplicantEmail());

        try {
            String status = event.getStatus();

            if ("APPLIED".equals(status)) {
                // Send application received confirmation
                emailService.sendApplicationReceived(
                        event.getApplicantEmail(),
                        event.getApplicantName(),
                        event.getJobTitle(),
                        event.getApplicationId());

            } else {
                // Send status update for all other statuses
                emailService.sendStatusUpdate(
                        event.getApplicantEmail(),
                        event.getApplicantName(),
                        event.getJobTitle(),
                        event.getStatus(),
                        event.getAdminRemarks(),
                        event.getApplicationId());
            }

            log.info("Notification processed successfully for " +
                    "application: {}", event.getApplicationId());

        } catch (Exception e) {
            log.error("Failed to process notification for " +
                            "application: {} error: {}",
                    event.getApplicationId(), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.USER_REGISTERED_QUEUE)
    public void handleUserRegistered(UserRegisteredEvent event) {
        log.info("Received user registered event for: {}",
                event.getEmail());
        try {
            emailService.sendWelcomeEmail(
                    event.getEmail(),
                    event.getName(),
                    event.getRole(),
                    event.getCompanyName());
        } catch (Exception e) {
            log.error("Failed to process welcome email for {}: {}",
                    event.getEmail(), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.INTERVIEW_QUEUE)
    public void handleInterviewScheduled(InterviewScheduledEvent event) {
        log.info("Received interview event for application: {}",
                event.getApplicationId());
        try {
            emailService.sendInterviewScheduled(
                    event.getApplicantEmail(),
                    event.getApplicantName(),
                    event.getJobTitle(),
                    event.getCompanyName(),
                    event.getInterviewTitle(),
                    event.getInterviewType(),
                    event.getInterviewerName(),
                    String.valueOf(event.getScheduledAt()),
                    event.getDurationMinutes(),
                    event.getMeetingLink(),
                    event.getLocation());
        } catch (Exception e) {
            log.error("Failed to process interview email for {}: {}",
                    event.getApplicantEmail(), e.getMessage());
        }
    }
}
