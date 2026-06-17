package com.zaphire2.applicationservice.listener;

import com.zaphire2.applicationservice.config.RabbitMQConfig;
import com.zaphire2.applicationservice.event.JobClosedEvent;
import com.zaphire2.applicationservice.event.JobDeletedEvent;
import com.zaphire2.applicationservice.event.UserDeletedEvent;
import com.zaphire2.applicationservice.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CascadeDeleteListener {

    private final ApplicationService applicationService;

    // ─── Listen for user deleted ─────────────────────────────────────
    @RabbitListener(queues = RabbitMQConfig.USER_DELETED_QUEUE)
    public void handleUserDeleted(UserDeletedEvent event) {
        log.info("Received UserDeletedEvent for: {}",
                event.getEmail());
        try {
            applicationService.deleteApplicationsByUser(
                    event.getEmail());
            log.info("Cascade deleted applications for user: {}",
                    event.getEmail());
        } catch (Exception e) {
            log.error("Failed to cascade delete for user {}: {}",
                    event.getEmail(), e.getMessage());
        }
    }

    // ─── Listen for job deleted ──────────────────────────────────────
    @RabbitListener(queues = RabbitMQConfig.JOB_DELETED_QUEUE)
    public void handleJobDeleted(JobDeletedEvent event) {
        log.info("Received JobDeletedEvent for job: {}",
                event.getJobId());
        try {
            applicationService.deleteApplicationsByJob(
                    event.getJobId());
            log.info("Cascade deleted applications for job: {}",
                    event.getJobId());
        } catch (Exception e) {
            log.error("Failed to cascade delete for job {}: {}",
                    event.getJobId(), e.getMessage());
        }
    }

    @RabbitListener(queues = RabbitMQConfig.JOB_CLOSED_QUEUE)
    public void handleJobClosed(JobClosedEvent event) {
        log.info("Received JobClosedEvent for job: {}",
                event.getJobId());
        try {
            applicationService.closeApplicationsByJob(
                    event.getJobId(),
                    event.getJobTitle(),
                    event.getCompanyName());
            log.info("Updated applications for closed job: {}",
                    event.getJobId());
        } catch (Exception e) {
            log.error("Failed to process job close for {}: {}",
                    event.getJobId(), e.getMessage());
        }
    }
}
