package com.zaphire2.applicationservice.controller;

import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

@RequestMapping("/api/applications")
@Tag(name = "Application API", description = "APIs for managing job applications")
public interface ApplicationApi {

    @PostMapping(value = "/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Apply for a job with resume — Job Seeker only")
    ResponseEntity<ApiResponse<ApplicationResponse>> applyWithResume(
            @RequestParam("jobId") Long jobId,
            @RequestParam("applicantName") String applicantName,
            @RequestParam("mobileNumber") String mobileNumber,
            @RequestParam(value = "address", required = false) String address,
            @RequestParam(value = "city", required = false) String city,
            @RequestParam(value = "linkedinUrl", required = false) String linkedinUrl,
            @RequestParam("totalExperience") Integer totalExperience,
            @RequestParam("skills") String skills,
            @RequestParam(value = "currentCompany", required = false) String currentCompany,
            @RequestParam(value = "currentDesignation", required = false) String currentDesignation,
            @RequestParam(value = "currentCTC", required = false) Double currentCTC,
            @RequestParam(value = "expectedCTC", required = false) Double expectedCTC,
            @RequestParam(value = "noticePeriod", required = false) String noticePeriod,
            @RequestParam(value = "coverLetter", required = false) String coverLetter,
            @RequestPart(value = "resume", required = false) MultipartFile resume,
            @RequestHeader("X-Auth-User") String applicantEmail,
            @RequestHeader("X-Auth-Role") String role);

    @GetMapping("/my-applications")
    @Operation(summary = "Get my applications — Job Seeker")
    ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getMyApplications(
            @RequestHeader("X-Auth-User") String email,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/job/{jobId}")
    @Operation(summary = "Get all applications for a job — Admin only")
    ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getApplicationsByJob(
            @PathVariable Long jobId,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/job/{jobId}/status")
    @Operation(summary = "Filter applications by status — Admin only")
    ResponseEntity<ApiResponse<Page<ApplicationResponse>>> getByStatus(
            @PathVariable Long jobId,
            @RequestParam ApplicationStatus status,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/{id}")
    @Operation(summary = "Get application by ID")
    ResponseEntity<ApiResponse<ApplicationResponse>> getById(
            @PathVariable Long id,
            @RequestHeader("X-Auth-User") String email,
            @RequestHeader("X-Auth-Role") String role);

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update application status — Admin only")
    ResponseEntity<ApiResponse<ApplicationResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            @RequestHeader("X-Auth-Role") String role);

    @DeleteMapping("/{id}/withdraw")
    @Operation(summary = "Withdraw application — Job Seeker only")
    ResponseEntity<ApiResponse<Void>> withdraw(
            @PathVariable Long id,
            @RequestHeader("X-Auth-User") String email);

    @GetMapping("/job/{jobId}/count")
    @Operation(summary = "Count applications for a job")
    ResponseEntity<ApiResponse<Long>> countApplications(
            @PathVariable Long jobId);

    @GetMapping("/{applicationId}/resume")
    @Operation(summary = "Get resume pre-signed URL — Admin only")
    ResponseEntity<ApiResponse<?>> getResume(
            @PathVariable Long applicationId,
            @RequestHeader("X-Auth-Role") String role,
            @RequestHeader("X-Auth-User") String adminEmail);
}
