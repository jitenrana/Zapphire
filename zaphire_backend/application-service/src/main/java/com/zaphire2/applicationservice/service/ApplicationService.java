package com.zaphire2.applicationservice.service;

import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

public interface ApplicationService {
    ApplicationResponse applyForJobWithResume(ApplyRequest request, MultipartFile resume, String applicantEmail);
    Page<ApplicationResponse> getMyApplications(String email, int page, int size);
    Page<ApplicationResponse> getApplicationsByJob(Long jobId, String role, int page, int size);
    Page<ApplicationResponse> getApplicationsByStatus(Long jobId, ApplicationStatus status, String role, int page, int size);
    ApplicationResponse getApplicationById(Long id, String email, String role);
    ApplicationResponse updateApplicationStatus(Long id, UpdateStatusRequest request, String role);
    ApiResponse<Void> withdrawApplication(Long id, String email);
    void deleteApplicationsByUser(String email);
    void deleteApplicationsByJob(Long jobId);
    long countApplicationsByJob(Long jobId);
    Map<String, String> getResumeUrl(Long applicationId, String role);
}