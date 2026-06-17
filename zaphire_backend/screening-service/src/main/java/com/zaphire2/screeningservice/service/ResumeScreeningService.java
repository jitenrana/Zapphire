package com.zaphire2.screeningservice.service;

import com.zaphire2.screeningservice.dto.ScreeningResultResponse;
import com.zaphire2.screeningservice.entity.ScreeningResult;
import org.springframework.data.domain.Page;

import java.util.List;

public interface ResumeScreeningService {
    ScreeningResultResponse screenResume(Long applicationId,
                                         String requesterEmail,
                                         String role);
    Page<ScreeningResultResponse> screenAllForJob(Long jobId,
                                                  List<Long> applicationIds,
                                                  String requesterEmail,
                                                  String role,
                                                  int page, int size);
    Page<ScreeningResultResponse> getRankedCandidates(Long jobId,
                                                      int page, int size,
                                                      String requesterEmail,
                                                      String role);
    Page<ScreeningResultResponse> getTopCandidates(Long jobId,
                                                   Double minScore,
                                                   int page, int size,
                                                   String requesterEmail,
                                                   String role);
    ScreeningResultResponse getByApplicationId(Long applicationId,
                                               String requesterEmail,
                                               String role);
    Page<ScreeningResultResponse> getByStatus(Long jobId,
                                              ScreeningResult.ScreeningStatus status,
                                              int page, int size,
                                              String requesterEmail,
                                              String role);
    long countByJobId(Long jobId, String requesterEmail, String role);
}
