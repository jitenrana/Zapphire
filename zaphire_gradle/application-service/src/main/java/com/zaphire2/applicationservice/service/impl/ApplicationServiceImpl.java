package com.zaphire2.applicationservice.service.impl;

import com.zaphire2.applicationservice.client.JobServiceClient;
import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.entity.Application;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import com.zaphire2.applicationservice.event.ApplicationStatusEvent;
import com.zaphire2.applicationservice.exception.*;
import com.zaphire2.applicationservice.repository.ApplicationRepository;
import com.zaphire2.applicationservice.config.RabbitMQConfig;
import com.zaphire2.applicationservice.service.ApplicationService;
import com.zaphire2.applicationservice.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobServiceClient jobServiceClient;
    private final RabbitTemplate rabbitTemplate;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional
    public ApplicationResponse applyForJobWithResume(ApplyRequest request,
                                                     MultipartFile resume,
                                                     String applicantEmail) {
        log.info("User {} applying for job ID: {} with resume",
                applicantEmail, request.getJobId());

        if (applicationRepository.existsByJobIdAndApplicantEmail(
                request.getJobId(), applicantEmail)) {
            throw new DuplicateApplicationException(
                    "You have already applied for this job");
        }

        ApiResponse<JobResponse> jobApiResponse = jobServiceClient
                .getJobById(request.getJobId(), applicantEmail, "JOB_SEEKER");
        JobResponse job = jobApiResponse.getData();

        if (job == null || !"OPEN".equals(job.getStatus())) {
            throw new JobNotOpenException(
                    "Job is not available for applications");
        }

        String resumeUrl = null;
        String resumeFileName = null;
        if (resume != null && !resume.isEmpty()) {
            try {
                resumeUrl = fileStorageService.uploadResume(
                        resume, applicantEmail);
                resumeFileName = resume.getOriginalFilename();
            } catch (IOException e) {
                log.error("Resume upload failed: {}", e.getMessage());
                throw new RuntimeException("Resume upload failed: "
                        + e.getMessage());
            }
        }

        Application application = Application.builder()
                .jobId(request.getJobId())
                .jobTitle(job.getTitle())
                .applicantEmail(applicantEmail)
                .applicantName(request.getApplicantName())
                .mobileNumber(request.getMobileNumber())
                .address(request.getAddress())
                .city(request.getCity())
                .linkedinUrl(request.getLinkedinUrl())
                .totalExperience(request.getTotalExperience())
                .skills(request.getSkills())
                .currentCompany(request.getCurrentCompany())
                .currentDesignation(request.getCurrentDesignation())
                .currentCTC(request.getCurrentCTC())
                .expectedCTC(request.getExpectedCTC())
                .noticePeriod(request.getNoticePeriod())
                .coverLetter(request.getCoverLetter())
                .resumeUrl(resumeUrl)
                .resumeFileName(resumeFileName)
                .build();

        Application saved = applicationRepository.save(application);
        log.info("Application saved with ID: {}", saved.getId());
        publishStatusEvent(saved, "APPLIED");
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getMyApplications(String email,
                                                       int page, int size) {
        log.info("Fetching applications for user: {}", email);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("appliedAt").descending());
        return applicationRepository.findByApplicantEmail(email, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getApplicationsByJob(Long jobId,
                                                          String role,
                                                          int page, int size) {
        log.info("Admin fetching applications for job ID: {}", jobId);
        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can view all applications");
        }
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("appliedAt").descending());
        return applicationRepository.findByJobId(jobId, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getApplicationsByStatus(
            Long jobId, ApplicationStatus status,
            String role, int page, int size) {
        log.info("Fetching applications for job {} with status {}",
                jobId, status);
        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can filter applications");
        }
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("appliedAt").descending());
        return applicationRepository
                .findByJobIdAndStatus(jobId, status, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationById(Long id,
                                                  String email,
                                                  String role) {
        log.info("Fetching application ID: {}", id);
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Application not found with ID: " + id));

        if ("JOB_SEEKER".equals(role)
                && !application.getApplicantEmail().equals(email)) {
            throw new UnauthorizedActionException(
                    "You can only view your own applications");
        }
        return toResponse(application);
    }

    @Override
    @Transactional
    public ApplicationResponse updateApplicationStatus(
            Long id, UpdateStatusRequest request, String role) {
        log.info("Admin updating status of application ID: {}", id);
        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can update application status");
        }
        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Application not found with ID: " + id));

        application.setStatus(request.getStatus());
        application.setAdminRemarks(request.getAdminRemarks());

        Application updated = applicationRepository.save(application);
        log.info("Application {} status updated to: {}",
                id, request.getStatus());
        publishStatusEvent(updated, request.getStatus().name());
        return toResponse(updated);
    }

    @Override
    @Transactional
    public ApiResponse<Void> withdrawApplication(Long id, String email) {
        log.info("User {} withdrawing application ID: {}", email, id);
        Application application = applicationRepository
                .findByIdAndApplicantEmail(id, email)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Application not found or not yours"));

        if (application.getStatus() != ApplicationStatus.APPLIED) {
            throw new UnauthorizedActionException(
                    "Cannot withdraw application in status: "
                            + application.getStatus());
        }
        applicationRepository.delete(application);
        log.info("Application {} withdrawn by {}", id, email);
        return ApiResponse.success("Application withdrawn successfully",
                null);
    }

    @Override
    @Transactional
    public void deleteApplicationsByUser(String email) {
        log.info("Deleting all applications for deleted user: {}", email);
        applicationRepository.deleteAllByApplicantEmail(email);
    }

    @Override
    @Transactional
    public void deleteApplicationsByJob(Long jobId) {
        log.info("Deleting all applications for deleted job: {}", jobId);
        applicationRepository.deleteAllByJobId(jobId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countApplicationsByJob(Long jobId) {
        return applicationRepository.countByJobId(jobId);
    }

    private void publishStatusEvent(Application application, String status) {
        try {
            ApplicationStatusEvent event = new ApplicationStatusEvent(
                    application.getId(),
                    application.getApplicantEmail(),
                    application.getApplicantName(),
                    application.getJobTitle(),
                    status,
                    application.getAdminRemarks()
            );
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.STATUS_ROUTING_KEY,
                    event);
            log.info("Status event published for application: {}",
                    application.getId());
        } catch (Exception e) {
            log.error("Failed to publish status event: {}",
                    e.getMessage());
        }
    }

    private ApplicationResponse toResponse(Application app) {
        return ApplicationResponse.builder()
                .id(app.getId())
                .jobId(app.getJobId())
                .jobTitle(app.getJobTitle())
                .applicantEmail(app.getApplicantEmail())
                .applicantName(app.getApplicantName())
                .mobileNumber(app.getMobileNumber())
                .address(app.getAddress())
                .city(app.getCity())
                .linkedinUrl(app.getLinkedinUrl())
                .totalExperience(app.getTotalExperience())
                .skills(app.getSkills())
                .currentCompany(app.getCurrentCompany())
                .currentDesignation(app.getCurrentDesignation())
                .currentCTC(app.getCurrentCTC())
                .expectedCTC(app.getExpectedCTC())
                .noticePeriod(app.getNoticePeriod())
                .resumeUrl(app.getResumeUrl())
                .resumeFileName(app.getResumeFileName())
                .coverLetter(app.getCoverLetter())
                .status(app.getStatus())
                .adminRemarks(app.getAdminRemarks())
                .appliedAt(app.getAppliedAt())
                .updatedAt(app.getUpdatedAt())
                .build();
    }
    
    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getResumeUrl(Long applicationId,
                                            String role) {
        log.info("Fetching resume URL for application: {}",
                applicationId);

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can access resumes");
        }

        Application application = applicationRepository
                .findById(applicationId)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Application not found with ID: "
                                + applicationId));

        if (application.getResumeUrl() == null
                || application.getResumeUrl().isEmpty()) {
            throw new RuntimeException(
                    "No resume uploaded for this application");
        }

        String presignedUrl = fileStorageService
                .generatePresignedUrl(application.getResumeUrl());

        log.info("Pre-signed resume URL generated for application: {}",
                applicationId);

        Map<String, String> response = new HashMap<>();
        response.put("applicationId", String.valueOf(applicationId));
        response.put("applicantEmail", application.getApplicantEmail());
        response.put("applicantName", application.getApplicantName());
        response.put("resumeFileName", application.getResumeFileName());
        response.put("resumeUrl", presignedUrl);
        response.put("expiresIn", "1 hour");
        response.put("message",
                "Pre-signed URL valid for 1 hour. Click to view or download.");
        return response;
    }
}
