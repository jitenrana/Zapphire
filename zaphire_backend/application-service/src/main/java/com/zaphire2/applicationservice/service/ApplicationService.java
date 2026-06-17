package com.zaphire2.applicationservice.service;

import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;

public interface ApplicationService {
    ApplicationResponse applyForJobWithResume(ApplyRequest request, MultipartFile resume, String applicantEmail);
    Page<ApplicationResponse> getMyApplications(String email, int page, int size);
    Page<ApplicationResponse> getApplicationsByJob(Long jobId,
                                                   String requesterEmail,
                                                   String role,
                                                   int page, int size);
    Page<ApplicationResponse> getApplicationsByStatus(Long jobId,
                                                      ApplicationStatus status,
                                                      String requesterEmail,
                                                      String role,
                                                      int page, int size);
    Page<ApplicationResponse> getRecruiterApplications(String recruiterEmail,
                                                       String role,
                                                       ApplicationStatus status,
                                                       int page, int size);
    ApplicationResponse getApplicationById(Long id, String email, String role);
    ApplicationResponse updateApplicationStatus(Long id,
                                                UpdateStatusRequest request,
                                                String actorEmail,
                                                String role);
    ApiResponse<Void> withdrawApplication(Long id, String email);
    void deleteApplicationsByUser(String email);
    void deleteApplicationsByJob(Long jobId);
    void closeApplicationsByJob(Long jobId,
                                String jobTitle,
                                String companyName);
    long countApplicationsByJob(Long jobId,
                                String requesterEmail,
                                String role);
    Map<String, String> getResumeUrl(Long applicationId,
                                     String requesterEmail,
                                     String role);
    InterviewResponse scheduleInterview(Long applicationId,
                                        InterviewRequest request,
                                        String actorEmail,
                                        String role);
    Page<InterviewResponse> getInterviews(Long applicationId,
                                          String requesterEmail,
                                          String role,
                                          int page,
                                          int size);
    InterviewResponse updateInterviewStatus(Long interviewId,
                                            UpdateInterviewStatusRequest request,
                                            String actorEmail,
                                            String role);
    Page<ApplicationActivityResponse> getActivity(Long applicationId,
                                                  String requesterEmail,
                                                  String role,
                                                  int page,
                                                  int size);
    ApiResponse<SavedJobResponse> saveJob(Long jobId, String candidateEmail);
    Page<SavedJobResponse> getSavedJobs(String candidateEmail,
                                        int page,
                                        int size);
    ApiResponse<Void> removeSavedJob(Long jobId, String candidateEmail);
    PipelineSummaryResponse getPipelineSummary(String recruiterEmail,
                                              String role);
}
