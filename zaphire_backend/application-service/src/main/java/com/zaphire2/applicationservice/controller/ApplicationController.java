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
            String role,
            int page,
            int size) {
        log.info("GET /api/applications/job/{}", jobId);
        return ResponseEntity.ok(ApiResponse.success("Applications fetched",
                applicationService.getApplicationsByJob(jobId, role, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getByStatus(
            Long jobId,
            ApplicationStatus status,
            String role,
            int page,
            int size) {
        log.info("GET /api/applications/job/{}/status/{}", jobId, status);
        return ResponseEntity.ok(ApiResponse.success("Filtered applications",
                applicationService.getApplicationsByStatus(
                        jobId, status, role, page, size)));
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
            String role) {
        log.info("PATCH /api/applications/{}/status", id);
        return ResponseEntity.ok(ApiResponse.success("Status updated",
                applicationService.updateApplicationStatus(id, request, role)));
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
            Long jobId) {
        log.info("GET /api/applications/job/{}/count", jobId);
        return ResponseEntity.ok(ApiResponse.success("Count fetched",
                applicationService.countApplicationsByJob(jobId)));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getResume(
            Long applicationId,
            String role,
            String adminEmail) {

        log.info("GET /api/applications/{}/resume by admin: {}",
                applicationId, adminEmail);

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error(
                            "Only admins can access resumes"));
        }

        Map<String, String> result =
                applicationService.getResumeUrl(applicationId, role);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Pre-signed resume URL generated successfully",
                        result));
    }
}