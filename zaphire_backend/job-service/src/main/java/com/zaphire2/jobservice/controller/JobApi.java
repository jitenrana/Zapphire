package com.zaphire2.jobservice.controller;

import com.zaphire2.jobservice.dto.ApiResponse;
import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.WorkMode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/jobs")
@Tag(name = "Job Posting API", description = "APIs for managing job postings")
public interface JobApi {

    @PostMapping
    @Operation(summary = "Create a new job — Admin only")
    ResponseEntity<ApiResponse<JobPostingResponse>> createJob(
            @Valid @RequestBody JobPostingRequest request,
            @RequestHeader("X-Auth-User") String postedBy,
            @RequestHeader("X-Auth-Role") String role);

    @GetMapping
    @Operation(summary = "Get all open jobs with pagination")
    ResponseEntity<ApiResponse<Page<JobPostingResponse>>> getAllOpenJobs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy);

    @GetMapping("/search")
    @Operation(summary = "Search open jobs by keyword")
    ResponseEntity<ApiResponse<Page<JobPostingResponse>>> searchJobs(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/{id}")
    @Operation(summary = "Get job by ID")
    ResponseEntity<ApiResponse<JobPostingResponse>> getJobById(
            @PathVariable Long id);

    @PutMapping("/{id}")
    @Operation(summary = "Update job — Admin only")
    ResponseEntity<ApiResponse<JobPostingResponse>> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody JobPostingRequest request,
            @RequestHeader("X-Auth-User") String updatedBy,
            @RequestHeader("X-Auth-Role") String role);

    @PatchMapping("/{id}/close")
    @Operation(summary = "Close job — Admin only")
    ResponseEntity<ApiResponse<Void>> closeJob(
            @PathVariable Long id,
            @RequestHeader("X-Auth-User") String closedBy,
            @RequestHeader("X-Auth-Role") String role);

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete job — Admin only")
    ResponseEntity<ApiResponse<Void>> deleteJob(
            @PathVariable Long id,
            @RequestHeader("X-Auth-User") String deletedBy,
            @RequestHeader("X-Auth-Role") String role);

    @GetMapping("/location")
    @Operation(summary = "Search jobs by location")
    ResponseEntity<ApiResponse<Page<JobPostingResponse>>> searchByLocation(
            @RequestParam String location,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/filter")
    @Operation(summary = "Search jobs by location and keyword")
    ResponseEntity<ApiResponse<Page<JobPostingResponse>>> filterJobs(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) EmploymentType employmentType,
            @RequestParam(required = false) WorkMode workMode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/my-jobs")
    @Operation(summary = "Get jobs posted by logged-in recruiter or admin")
    ResponseEntity<ApiResponse<Page<JobPostingResponse>>> getMyJobs(
            @RequestHeader("X-Auth-User") String postedBy,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);
}
