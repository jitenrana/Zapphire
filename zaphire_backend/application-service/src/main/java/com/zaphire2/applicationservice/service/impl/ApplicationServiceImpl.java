package com.zaphire2.applicationservice.service.impl;

import com.zaphire2.applicationservice.client.JobServiceClient;
import com.zaphire2.applicationservice.config.RabbitMQConfig;
import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.entity.Application;
import com.zaphire2.applicationservice.entity.ApplicationActivity;
import com.zaphire2.applicationservice.entity.InterviewSchedule;
import com.zaphire2.applicationservice.entity.SavedJob;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import com.zaphire2.applicationservice.enums.InterviewStatus;
import com.zaphire2.applicationservice.event.ApplicationStatusEvent;
import com.zaphire2.applicationservice.event.InterviewScheduledEvent;
import com.zaphire2.applicationservice.exception.ApplicationNotFoundException;
import com.zaphire2.applicationservice.exception.DuplicateApplicationException;
import com.zaphire2.applicationservice.exception.JobNotOpenException;
import com.zaphire2.applicationservice.exception.UnauthorizedActionException;
import com.zaphire2.applicationservice.repository.ApplicationActivityRepository;
import com.zaphire2.applicationservice.repository.ApplicationRepository;
import com.zaphire2.applicationservice.repository.InterviewScheduleRepository;
import com.zaphire2.applicationservice.repository.SavedJobRepository;
import com.zaphire2.applicationservice.service.ApplicationService;
import com.zaphire2.applicationservice.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final ApplicationActivityRepository activityRepository;
    private final InterviewScheduleRepository interviewRepository;
    private final SavedJobRepository savedJobRepository;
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

        ApiResponse<JobResponse> jobApiResponse = jobServiceClient
                .getJobById(request.getJobId(), applicantEmail, "JOB_SEEKER");
        JobResponse job = jobApiResponse.getData();

        if (job == null || !"OPEN".equals(job.getStatus())) {
            throw new JobNotOpenException(
                    "Job is not available for applications");
        }

        Application application = applicationRepository
                .findByJobIdAndApplicantEmail(request.getJobId(),
                        applicantEmail)
                .orElse(null);

        if (application != null
                && application.getStatus() != ApplicationStatus.WITHDRAWN) {
            throw new DuplicateApplicationException(
                    "You have already applied for this job");
        }

        String resumeUrl = application != null
                ? application.getResumeUrl()
                : null;
        String resumeFileName = application != null
                ? application.getResumeFileName()
                : null;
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

        if (application == null) {
            application = Application.builder().build();
        }

        application.setJobId(request.getJobId());
        application.setJobTitle(job.getTitle());
        application.setCompanyName(job.getCompanyName());
        application.setRecruiterEmail(job.getPostedBy());
        application.setApplicantEmail(applicantEmail);
        application.setApplicantName(request.getApplicantName());
        application.setMobileNumber(request.getMobileNumber());
        application.setAddress(request.getAddress());
        application.setCity(request.getCity());
        application.setLinkedinUrl(request.getLinkedinUrl());
        application.setTotalExperience(request.getTotalExperience());
        application.setSkills(request.getSkills());
        application.setCurrentCompany(request.getCurrentCompany());
        application.setCurrentDesignation(request.getCurrentDesignation());
        application.setCurrentCTC(request.getCurrentCTC());
        application.setExpectedCTC(request.getExpectedCTC());
        application.setNoticePeriod(request.getNoticePeriod());
        application.setCoverLetter(request.getCoverLetter());
        application.setResumeUrl(resumeUrl);
        application.setResumeFileName(resumeFileName);
        application.setStatus(ApplicationStatus.APPLIED);
        application.setAdminRemarks(null);
        application.setScreeningScore(null);
        application.setLastStageChangedAt(LocalDateTime.now());

        Application saved = applicationRepository.save(application);
        logActivity(saved.getId(),
                "Application submitted",
                "Candidate applied for " + saved.getJobTitle(),
                applicantEmail,
                "JOB_SEEKER");
        publishStatusEvent(saved, ApplicationStatus.APPLIED.name());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getMyApplications(String email,
                                                       int page, int size) {
        log.info("Fetching applications for user: {}", email);
        return applicationRepository.findByApplicantEmail(
                        email, pageRequest(page, size, "appliedAt"))
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getApplicationsByJob(
            Long jobId,
            String requesterEmail,
            String role,
            int page,
            int size) {
        authorizeJobAccess(jobId, requesterEmail, role);
        return applicationRepository.findByJobId(
                        jobId, pageRequest(page, size, "appliedAt"))
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getApplicationsByStatus(
            Long jobId,
            ApplicationStatus status,
            String requesterEmail,
            String role,
            int page,
            int size) {
        authorizeJobAccess(jobId, requesterEmail, role);
        return applicationRepository.findByJobIdAndStatus(
                        jobId, status, pageRequest(page, size, "appliedAt"))
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getRecruiterApplications(
            String recruiterEmail,
            String role,
            ApplicationStatus status,
            int page,
            int size) {
        if (!isRecruiterOrAdmin(role)) {
            throw new UnauthorizedActionException(
                    "Only recruiters and admins can view recruiter applications");
        }

        Pageable pageable = pageRequest(page, size, "lastStageChangedAt");
        if (status == null) {
            return applicationRepository.findByRecruiterEmail(
                            recruiterEmail, pageable)
                    .map(this::toResponse);
        }
        return applicationRepository.findByRecruiterEmailAndStatus(
                        recruiterEmail, status, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationResponse getApplicationById(Long id,
                                                  String email,
                                                  String role) {
        Application application = findApplication(id);
        authorizeApplicationAccess(application, email, role, true);
        return toResponse(application);
    }

    @Override
    @Transactional
    public ApplicationResponse updateApplicationStatus(
            Long id,
            UpdateStatusRequest request,
            String actorEmail,
            String role) {
        Application application = findApplication(id);
        authorizeApplicationAccess(application, actorEmail, role, false);

        application.setStatus(request.getStatus());
        application.setAdminRemarks(request.getAdminRemarks());
        if (request.getScreeningScore() != null) {
            application.setScreeningScore(request.getScreeningScore());
        }
        application.setLastStageChangedAt(LocalDateTime.now());

        Application updated = applicationRepository.save(application);
        logActivity(updated.getId(),
                "Application status updated",
                "Status changed to " + request.getStatus(),
                actorEmail,
                role);
        publishStatusEvent(updated, request.getStatus().name());
        return toResponse(updated);
    }

    @Override
    @Transactional
    public ApiResponse<Void> withdrawApplication(Long id, String email) {
        Application application = applicationRepository
                .findByIdAndApplicantEmail(id, email)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Application not found or not yours"));

        if (application.getStatus() == ApplicationStatus.HIRED
                || application.getStatus() == ApplicationStatus.REJECTED
                || application.getStatus() == ApplicationStatus.OFFERED
                || application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new UnauthorizedActionException(
                    "Cannot withdraw application in status: "
                            + application.getStatus());
        }

        application.setStatus(ApplicationStatus.WITHDRAWN);
        application.setAdminRemarks("Candidate withdrew the application");
        application.setLastStageChangedAt(LocalDateTime.now());
        applicationRepository.save(application);
        logActivity(application.getId(),
                "Application withdrawn",
                "Candidate withdrew the application",
                email,
                "JOB_SEEKER");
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
    @Transactional
    public void closeApplicationsByJob(Long jobId,
                                       String jobTitle,
                                       String companyName) {
        List<Application> applications = applicationRepository
                .findAllByJobId(jobId);
        for (Application application : applications) {
            if (application.getStatus() == ApplicationStatus.HIRED
                    || application.getStatus() == ApplicationStatus.REJECTED
                    || application.getStatus() == ApplicationStatus.WITHDRAWN) {
                continue;
            }
            application.setStatus(ApplicationStatus.REJECTED);
            application.setAdminRemarks(
                    "The role was closed before the process completed");
            application.setLastStageChangedAt(LocalDateTime.now());
            Application updated = applicationRepository.save(application);
            logActivity(updated.getId(),
                    "Job closed",
                    "Application closed because " + jobTitle
                            + " at " + companyName + " was closed",
                    updated.getRecruiterEmail(),
                    "RECRUITER");
            publishStatusEvent(updated, ApplicationStatus.REJECTED.name());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public long countApplicationsByJob(Long jobId,
                                       String requesterEmail,
                                       String role) {
        authorizeJobAccess(jobId, requesterEmail, role);
        return applicationRepository.countByJobId(jobId);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> getResumeUrl(Long applicationId,
                                            String requesterEmail,
                                            String role) {
        Application application = findApplication(applicationId);
        authorizeApplicationAccess(application, requesterEmail, role, true);

        if (!StringUtils.hasText(application.getResumeUrl())) {
            throw new RuntimeException(
                    "No resume uploaded for this application");
        }

        String presignedUrl = fileStorageService
                .generatePresignedUrl(application.getResumeUrl());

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

    @Override
    @Transactional
    public InterviewResponse scheduleInterview(Long applicationId,
                                               InterviewRequest request,
                                               String actorEmail,
                                               String role) {
        Application application = findApplication(applicationId);
        authorizeApplicationAccess(application, actorEmail, role, false);

        InterviewSchedule interview = InterviewSchedule.builder()
                .applicationId(applicationId)
                .interviewTitle(request.getInterviewTitle())
                .interviewType(request.getInterviewType())
                .interviewerName(request.getInterviewerName())
                .interviewerEmail(request.getInterviewerEmail())
                .scheduledAt(request.getScheduledAt())
                .durationMinutes(request.getDurationMinutes())
                .meetingLink(request.getMeetingLink())
                .location(request.getLocation())
                .notes(request.getNotes())
                .status(InterviewStatus.SCHEDULED)
                .build();

        InterviewSchedule savedInterview = interviewRepository.save(interview);
        application.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
        application.setLastStageChangedAt(LocalDateTime.now());
        application.setAdminRemarks("Interview scheduled for "
                + request.getScheduledAt());
        applicationRepository.save(application);

        logActivity(applicationId,
                "Interview scheduled",
                request.getInterviewTitle() + " on " + request.getScheduledAt(),
                actorEmail,
                role);
        publishInterviewScheduledEvent(application, savedInterview);
        return toResponse(savedInterview);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InterviewResponse> getInterviews(Long applicationId,
                                                 String requesterEmail,
                                                 String role,
                                                 int page,
                                                 int size) {
        Application application = findApplication(applicationId);
        authorizeApplicationAccess(application, requesterEmail, role, true);
        return interviewRepository.findByApplicationId(
                        applicationId, pageRequest(page, size, "scheduledAt"))
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public InterviewResponse updateInterviewStatus(
            Long interviewId,
            UpdateInterviewStatusRequest request,
            String actorEmail,
            String role) {
        InterviewSchedule interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Interview not found with ID: " + interviewId));
        Application application = findApplication(interview.getApplicationId());
        authorizeApplicationAccess(application, actorEmail, role, false);

        interview.setStatus(request.getStatus());
        if (request.getNotes() != null) {
            interview.setNotes(request.getNotes());
        }

        if (request.getStatus() == InterviewStatus.COMPLETED) {
            application.setStatus(ApplicationStatus.INTERVIEW_COMPLETED);
            application.setLastStageChangedAt(LocalDateTime.now());
            application.setAdminRemarks("Interview completed");
            publishStatusEvent(application, ApplicationStatus.INTERVIEW_COMPLETED.name());
        } else if (request.getStatus() == InterviewStatus.CANCELLED) {
            application.setStatus(ApplicationStatus.SHORTLISTED);
            application.setLastStageChangedAt(LocalDateTime.now());
            application.setAdminRemarks("Interview cancelled");
        }

        applicationRepository.save(application);
        InterviewSchedule updated = interviewRepository.save(interview);
        logActivity(application.getId(),
                "Interview status updated",
                "Interview marked as " + request.getStatus(),
                actorEmail,
                role);
        return toResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationActivityResponse> getActivity(
            Long applicationId,
            String requesterEmail,
            String role,
            int page,
            int size) {
        Application application = findApplication(applicationId);
        authorizeApplicationAccess(application, requesterEmail, role, true);
        return activityRepository.findByApplicationId(
                        applicationId, pageRequest(page, size, "createdAt"))
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public ApiResponse<SavedJobResponse> saveJob(Long jobId,
                                                 String candidateEmail) {
        if (savedJobRepository.existsByCandidateEmailAndJobId(
                candidateEmail, jobId)) {
            throw new IllegalArgumentException(
                    "Job is already saved");
        }

        JobResponse job = jobServiceClient.getJobById(
                jobId, candidateEmail, "JOB_SEEKER").getData();
        if (job == null || !"OPEN".equals(job.getStatus())) {
            throw new JobNotOpenException(
                    "Only open jobs can be saved");
        }

        SavedJob savedJob = savedJobRepository.save(SavedJob.builder()
                .jobId(jobId)
                .candidateEmail(candidateEmail)
                .jobTitle(job.getTitle())
                .companyName(job.getCompanyName())
                .location(job.getLocation())
                .department(job.getDepartment())
                .jobStatus(job.getStatus())
                .build());

        return ApiResponse.success("Job saved successfully",
                toResponse(savedJob));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SavedJobResponse> getSavedJobs(String candidateEmail,
                                               int page,
                                               int size) {
        return savedJobRepository.findByCandidateEmail(
                        candidateEmail, pageRequest(page, size, "savedAt"))
                .map(this::toResponse);
    }

    @Override
    @Transactional
    public ApiResponse<Void> removeSavedJob(Long jobId,
                                            String candidateEmail) {
        if (!savedJobRepository.existsByCandidateEmailAndJobId(
                candidateEmail, jobId)) {
            throw new ApplicationNotFoundException("Saved job not found");
        }
        savedJobRepository.deleteByCandidateEmailAndJobId(
                candidateEmail, jobId);
        return ApiResponse.success("Saved job removed successfully", null);
    }

    @Override
    @Transactional(readOnly = true)
    public PipelineSummaryResponse getPipelineSummary(String recruiterEmail,
                                                      String role) {
        if (!isRecruiterOrAdmin(role)) {
            throw new UnauthorizedActionException(
                    "Only recruiters and admins can view pipeline summary");
        }
        return PipelineSummaryResponse.builder()
                .totalApplications(applicationRepository
                        .countByRecruiterEmail(recruiterEmail))
                .applied(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.APPLIED))
                .underReview(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.UNDER_REVIEW))
                .screeningCompleted(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.SCREENING_COMPLETED))
                .shortlisted(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.SHORTLISTED))
                .interviewsScheduled(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.INTERVIEW_SCHEDULED))
                .interviewsCompleted(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.INTERVIEW_COMPLETED))
                .offered(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.OFFERED))
                .hired(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.HIRED))
                .rejected(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.REJECTED))
                .withdrawn(applicationRepository
                        .countByRecruiterEmailAndStatus(recruiterEmail,
                                ApplicationStatus.WITHDRAWN))
                .build();
    }

    private Application findApplication(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new ApplicationNotFoundException(
                        "Application not found with ID: " + id));
    }

    private void authorizeJobAccess(Long jobId,
                                    String requesterEmail,
                                    String role) {
        if ("ADMIN".equals(role)) {
            return;
        }
        if (!"RECRUITER".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only recruiters and admins can access job applications");
        }

        JobResponse job = jobServiceClient.getJobById(
                jobId, requesterEmail, role).getData();
        if (job == null
                || !requesterEmail.equalsIgnoreCase(job.getPostedBy())) {
            throw new UnauthorizedActionException(
                    "You do not have access to this job's applications");
        }
    }

    private void authorizeApplicationAccess(Application application,
                                            String requesterEmail,
                                            String role,
                                            boolean allowCandidateAccess) {
        if ("ADMIN".equals(role)) {
            return;
        }
        if ("RECRUITER".equals(role)
                && requesterEmail.equalsIgnoreCase(
                application.getRecruiterEmail())) {
            return;
        }
        if (allowCandidateAccess
                && "JOB_SEEKER".equals(role)
                && requesterEmail.equalsIgnoreCase(
                application.getApplicantEmail())) {
            return;
        }
        throw new UnauthorizedActionException(
                "You do not have access to this application");
    }

    private boolean isRecruiterOrAdmin(String role) {
        return "ADMIN".equals(role) || "RECRUITER".equals(role);
    }

    private Pageable pageRequest(int page, int size, String sortBy) {
        return PageRequest.of(page, size, Sort.by(sortBy).descending());
    }

    private void publishStatusEvent(Application application,
                                    String status) {
        try {
            ApplicationStatusEvent event = new ApplicationStatusEvent(
                    application.getId(),
                    application.getApplicantEmail(),
                    application.getApplicantName(),
                    application.getJobTitle(),
                    application.getCompanyName(),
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
                    e.getMessage(), e);
        }
    }

    private void publishInterviewScheduledEvent(Application application,
                                                InterviewSchedule interview) {
        try {
            InterviewScheduledEvent event =
                    new InterviewScheduledEvent(
                            application.getId(),
                            application.getApplicantEmail(),
                            application.getApplicantName(),
                            application.getJobTitle(),
                            application.getCompanyName(),
                            interview.getInterviewTitle(),
                            interview.getInterviewType(),
                            interview.getInterviewerName(),
                            interview.getScheduledAt(),
                            interview.getDurationMinutes(),
                            interview.getMeetingLink(),
                            interview.getLocation()
                    );
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.INTERVIEW_ROUTING_KEY,
                    event);
            log.info("InterviewScheduledEvent published for application: {}",
                    application.getId());
        } catch (Exception e) {
            log.error("Failed to publish interview event: {}",
                    e.getMessage(), e);
        }
    }

    private void logActivity(Long applicationId,
                             String title,
                             String description,
                             String actorEmail,
                             String actorRole) {
        activityRepository.save(ApplicationActivity.builder()
                .applicationId(applicationId)
                .title(title)
                .description(description)
                .actorEmail(actorEmail)
                .actorRole(actorRole)
                .build());
    }

    private ApplicationResponse toResponse(Application app) {
        return ApplicationResponse.builder()
                .id(app.getId())
                .jobId(app.getJobId())
                .jobTitle(app.getJobTitle())
                .companyName(app.getCompanyName())
                .recruiterEmail(app.getRecruiterEmail())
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
                .screeningScore(app.getScreeningScore())
                .lastStageChangedAt(app.getLastStageChangedAt())
                .appliedAt(app.getAppliedAt())
                .updatedAt(app.getUpdatedAt())
                .build();
    }

    private InterviewResponse toResponse(InterviewSchedule interview) {
        return InterviewResponse.builder()
                .id(interview.getId())
                .applicationId(interview.getApplicationId())
                .interviewTitle(interview.getInterviewTitle())
                .interviewType(interview.getInterviewType())
                .interviewerName(interview.getInterviewerName())
                .interviewerEmail(interview.getInterviewerEmail())
                .scheduledAt(interview.getScheduledAt())
                .durationMinutes(interview.getDurationMinutes())
                .meetingLink(interview.getMeetingLink())
                .location(interview.getLocation())
                .notes(interview.getNotes())
                .status(interview.getStatus())
                .createdAt(interview.getCreatedAt())
                .updatedAt(interview.getUpdatedAt())
                .build();
    }

    private ApplicationActivityResponse toResponse(ApplicationActivity activity) {
        return ApplicationActivityResponse.builder()
                .id(activity.getId())
                .title(activity.getTitle())
                .description(activity.getDescription())
                .actorEmail(activity.getActorEmail())
                .actorRole(activity.getActorRole())
                .createdAt(activity.getCreatedAt())
                .build();
    }

    private SavedJobResponse toResponse(SavedJob savedJob) {
        return SavedJobResponse.builder()
                .id(savedJob.getId())
                .jobId(savedJob.getJobId())
                .jobTitle(savedJob.getJobTitle())
                .companyName(savedJob.getCompanyName())
                .location(savedJob.getLocation())
                .department(savedJob.getDepartment())
                .jobStatus(savedJob.getJobStatus())
                .savedAt(savedJob.getSavedAt())
                .build();
    }
}
