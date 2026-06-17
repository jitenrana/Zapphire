package com.zaphire2.jobservice.service;

import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.WorkMode;
import com.zaphire2.jobservice.dto.ApiResponse;
import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import org.springframework.data.domain.Page;

public interface JobService {
    JobPostingResponse createJob(JobPostingRequest request, String postedBy, String role);
    Page<JobPostingResponse> getAllOpenJobs(int page, int size, String sortBy);
    Page<JobPostingResponse> searchJobs(String keyword, int page, int size);
    JobPostingResponse getJobById(Long id);
    JobPostingResponse updateJob(Long id, JobPostingRequest request, String updatedBy, String role);
    ApiResponse<Void> closeJob(Long id, String closedBy, String role);
    ApiResponse<Void> deleteJob(Long id, String email, String role);
    Page<JobPostingResponse> getMyPostedJobs(String postedBy, String role, int page, int size);
    Page<JobPostingResponse> searchByLocation(String location, int page, int size);
    Page<JobPostingResponse> filterJobs(String location,
                                        String keyword,
                                        String department,
                                        EmploymentType employmentType,
                                        WorkMode workMode,
                                        int page,
                                        int size);
}
