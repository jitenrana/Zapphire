package com.zaphire2.applicationservice.controller;

import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import com.zaphire2.applicationservice.service.ApplicationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ApplicationController implements ApplicationApi {

    private final ApplicationService applicationService;

    @Override
    public ResponseEntity<ApiResponse<ApplicationResponse>> applyWithResume(
            Long jobId,
            String applicantName,
            String mobileNumber,
            String address,
            String city,
            String linkedinUrl,
            Integer totalExperience,
            String skills,
            String currentCompany,
            String currentDesignation,
            Double currentCTC,
            Double expectedCTC,
            String noticePeriod,
            String coverLetter,
            MultipartFile resume,
            String applicantEmail,
            String role) {

        log.info("POST /api/applications/apply by: {}", applicantEmail);

        if (!"JOB_SEEKER".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only job seekers can apply"));
        }

        ApplyRequest request = new ApplyRequest();
        request.setJobId(jobId);
        request.setApplicantName(applicantName);
        request.setMobileNumber(mobileNumber);
        request.setAddress(address);
        request.setCity(city);
        request.setLinkedinUrl(linkedinUrl);
        request.setTotalExperience(totalExperience);
        request.setSkills(skills);
        request.setCurrentCompany(currentCompany);
        request.setCurrentDesignation(currentDesignation);
        request.setCurrentCTC(currentCTC);
        request.setExpectedCTC(expectedCTC);
        request.setNoticePeriod(noticePeriod);
        request.setCoverLetter(coverLetter);

        ApplicationResponse response = applicationService
                .applyForJobWithResume(request, resume, applicantEmail);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Applied successfully", response));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getMyApplications(
            String email,
            int page,
            int size) {
        log.info("GET /api/applications/my-applications for: {}", email);
        return ResponseEntity.ok(ApiResponse.success("Applications fetched",
                applicationService.getMyApplications(email, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getApplicationsByJob(
            Long jobId,
            String requesterEmail,
            String role,
            int page,
            int size) {
        log.info("GET /api/applications/job/{}", jobId);
        return ResponseEntity.ok(ApiResponse.success("Applications fetched",
                applicationService.getApplicationsByJob(
                        jobId, requesterEmail, role, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getByStatus(
            Long jobId,
            ApplicationStatus status,
            String requesterEmail,
            String role,
            int page,
            int size) {
        log.info("GET /api/applications/job/{}/status/{}", jobId, status);
        return ResponseEntity.ok(ApiResponse.success("Filtered applications",
                applicationService.getApplicationsByStatus(
                        jobId, status, requesterEmail, role, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getRecruiterApplications(
            String recruiterEmail,
            String role,
            ApplicationStatus status,
            int page,
            int size) {
        log.info("GET /api/applications/recruiter for: {}", recruiterEmail);
        return ResponseEntity.ok(ApiResponse.success("Recruiter applications fetched",
                applicationService.getRecruiterApplications(
                        recruiterEmail, role, status, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<ApplicationResponse>> getById(
            Long id,
            String email,
            String role) {
        log.info("GET /api/applications/{}", id);
        return ResponseEntity.ok(ApiResponse.success("Application fetched",
                applicationService.getApplicationById(id, email, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            Long id,
            UpdateStatusRequest request,
            String actorEmail,
            String role) {
        log.info("PATCH /api/applications/{}/status", id);
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                applicationService.updateApplicationStatus(
                        id, request, actorEmail, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<Void>> withdraw(
            Long id,
            String email) {
        log.info("DELETE /api/applications/{}/withdraw by: {}", id, email);
        return ResponseEntity.ok(
                applicationService.withdrawApplication(id, email));
    }

    @Override
    public ResponseEntity<ApiResponse<Long>> countApplications(
            Long jobId,
            String requesterEmail,
            String role) {
        log.info("GET /api/applications/job/{}/count", jobId);
        return ResponseEntity.ok(ApiResponse.success("Count fetched",
                applicationService.countApplicationsByJob(
                        jobId, requesterEmail, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getResume(
            Long applicationId,
            String role,
            String requesterEmail) {

        log.info("GET /api/applications/{}/resume by: {}",
                applicationId, requesterEmail);

        Map<String, String> result =
                applicationService.getResumeUrl(
                        applicationId, requesterEmail, role);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Pre-signed resume URL generated successfully",
                        result));
    }

    @Override
    public ResponseEntity<ApiResponse<InterviewResponse>> scheduleInterview(
            Long applicationId,
            InterviewRequest request,
            String actorEmail,
            String role) {
        log.info("POST /api/applications/{}/interviews by {}",
                applicationId, actorEmail);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Interview scheduled",
                        applicationService.scheduleInterview(
                                applicationId, request, actorEmail, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<InterviewResponse>>> getInterviews(
            Long applicationId,
            String requesterEmail,
            String role,
            int page,
            int size) {
        log.info("GET /api/applications/{}/interviews", applicationId);
        return ResponseEntity.ok(ApiResponse.success(
                "Interviews fetched",
                applicationService.getInterviews(
                        applicationId, requesterEmail, role, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<InterviewResponse>> updateInterviewStatus(
            Long interviewId,
            UpdateInterviewStatusRequest request,
            String actorEmail,
            String role) {
        log.info("PATCH /api/applications/interviews/{}", interviewId);
        return ResponseEntity.ok(ApiResponse.success(
                "Interview updated",
                applicationService.updateInterviewStatus(
                        interviewId, request, actorEmail, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<ApplicationActivityResponse>>> getActivity(
            Long applicationId,
            String requesterEmail,
            String role,
            int page,
            int size) {
        log.info("GET /api/applications/{}/activity", applicationId);
        return ResponseEntity.ok(ApiResponse.success(
                "Activity fetched",
                applicationService.getActivity(
                        applicationId, requesterEmail, role, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<SavedJobResponse>> saveJob(
            Long jobId,
            String candidateEmail,
            String role) {
        if (!"JOB_SEEKER".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only job seekers can save jobs"));
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(applicationService.saveJob(jobId, candidateEmail));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<SavedJobResponse>>> getSavedJobs(
            String candidateEmail,
            String role,
            int page,
            int size) {
        if (!"JOB_SEEKER".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only job seekers can view saved jobs"));
        }
        return ResponseEntity.ok(ApiResponse.success(
                "Saved jobs fetched",
                applicationService.getSavedJobs(candidateEmail, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Void>> removeSavedJob(
            Long jobId,
            String candidateEmail,
            String role) {
        if (!"JOB_SEEKER".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Only job seekers can remove saved jobs"));
        }
        return ResponseEntity.ok(
                applicationService.removeSavedJob(jobId, candidateEmail));
    }

    @Override
    public ResponseEntity<ApiResponse<PipelineSummaryResponse>> getPipelineSummary(
            String recruiterEmail,
            String role) {
        return ResponseEntity.ok(ApiResponse.success(
                "Pipeline summary fetched",
                applicationService.getPipelineSummary(recruiterEmail, role)));
    }
}
