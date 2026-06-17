package com.zaphire2.jobservice.controller;

import com.zaphire2.jobservice.dto.ApiResponse;
import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.WorkMode;
import com.zaphire2.jobservice.service.JobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class JobController implements JobApi {

    private final JobService jobService;

    @Override
    public ResponseEntity<ApiResponse<JobPostingResponse>> createJob(
            JobPostingRequest request,
            String postedBy,
            String role) {
        log.info("POST /api/jobs by: {}", postedBy);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Job created",
                        jobService.createJob(request, postedBy, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<JobPostingResponse>>> getAllOpenJobs(
            int page,
            int size,
            String sortBy) {
        log.info("GET /api/jobs page:{} size:{}", page, size);
        return ResponseEntity.ok(ApiResponse.success("Jobs fetched",
                jobService.getAllOpenJobs(page, size, sortBy)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<JobPostingResponse>>> searchJobs(
            String keyword,
            int page,
            int size) {
        log.info("GET /api/jobs/search keyword:{}", keyword);
        return ResponseEntity.ok(ApiResponse.success("Search results",
                jobService.searchJobs(keyword, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<JobPostingResponse>> getJobById(
            Long id) {
        log.info("GET /api/jobs/{}", id);
        return ResponseEntity.ok(ApiResponse.success("Job fetched",
                jobService.getJobById(id)));
    }

    @Override
    public ResponseEntity<ApiResponse<JobPostingResponse>> updateJob(
            Long id,
            JobPostingRequest request,
            String updatedBy,
            String role) {
        log.info("PUT /api/jobs/{} by:{}", id, updatedBy);
        return ResponseEntity.ok(ApiResponse.success("Job updated",
                jobService.updateJob(id, request, updatedBy, role)));
    }

    @Override
    public ResponseEntity<ApiResponse<Void>> closeJob(
            Long id,
            String closedBy,
            String role) {
        log.info("PATCH /api/jobs/{}/close by:{}", id, closedBy);
        return ResponseEntity.ok(jobService.closeJob(id, closedBy, role));
    }

    @Override
    public ResponseEntity<ApiResponse<Void>> deleteJob(
            Long id,
            String deletedBy,
            String role) {
        log.info("DELETE /api/jobs/{} by:{}", id, deletedBy);
        return ResponseEntity.ok(jobService.deleteJob(id, deletedBy, role));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<JobPostingResponse>>> searchByLocation(
            String location,
            int page,
            int size) {
        log.info("GET /api/jobs/location?location={}", location);
        return ResponseEntity.ok(ApiResponse.success("Jobs by location",
                jobService.searchByLocation(location, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<JobPostingResponse>>> filterJobs(
            String location,
            String keyword,
            String department,
            EmploymentType employmentType,
            WorkMode workMode,
            int page,
            int size) {
        log.info("GET /api/jobs/filter location:{} keyword:{} dept:{} employmentType:{} workMode:{}",
                location, keyword, department, employmentType, workMode);
        return ResponseEntity.ok(ApiResponse.success("Filtered jobs",
                jobService.filterJobs(location, keyword, department,
                        employmentType, workMode, page, size)));
    }

    @Override
    public ResponseEntity<ApiResponse<Page<JobPostingResponse>>> getMyJobs(
            String postedBy,
            String role,
            int page,
            int size) {
        log.info("GET /api/jobs/my-jobs by:{}", postedBy);
        return ResponseEntity.ok(ApiResponse.success("Your jobs fetched",
                jobService.getMyPostedJobs(postedBy, role, page, size)));
    }
}
