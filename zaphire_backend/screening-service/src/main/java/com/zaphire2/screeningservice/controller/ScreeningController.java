package com.zaphire2.screeningservice.controller;

import com.zaphire2.screeningservice.dto.ApiResponse;
import com.zaphire2.screeningservice.dto.ScreeningResultResponse;
import com.zaphire2.screeningservice.entity.ScreeningResult;
import com.zaphire2.screeningservice.service.ResumeScreeningService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
public class ScreeningController implements ScreeningApi {

    private final ResumeScreeningService screeningService;

    private boolean isNotAllowedRole(String role) {
        return !"ADMIN".equals(role) && !"RECRUITER".equals(role);
    }

    private ResponseEntity<ApiResponse<?>> forbiddenResponse() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(
                        "Access denied. Only recruiters and admins can access screening results."));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> screenResume(
            Long applicationId,
            String requesterEmail,
            String role) {

        log.info("POST /api/screening/screen/{} by: {}",
                applicationId, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        ScreeningResultResponse result =
                screeningService.screenResume(applicationId,
                        requesterEmail, role);
        return ResponseEntity.ok(
                ApiResponse.success("Screening completed", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> screenAll(
            Long jobId,
            List<Long> applicationIds,
            String requesterEmail,
            String role,
            int page,
            int size) {

        log.info("POST /api/screening/screen-all/{} by: {}",
                jobId, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> results =
                screeningService.screenAllForJob(
                        jobId, applicationIds, requesterEmail,
                        role, page, size);
        return ResponseEntity.ok(ApiResponse.success(
                "Screening completed. Results ranked by score.",
                results));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getRanked(
            Long jobId,
            String requesterEmail,
            String role,
            int page,
            int size) {

        log.info("GET /api/screening/ranked/{} by: {}",
                jobId, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> result =
                screeningService.getRankedCandidates(
                        jobId, page, size, requesterEmail, role);
        return ResponseEntity.ok(
                ApiResponse.success("Ranked candidates", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getTop(
            Long jobId,
            Double minScore,
            String requesterEmail,
            String role,
            int page,
            int size) {

        log.info("GET /api/screening/top/{} minScore:{} by: {}",
                jobId, minScore, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> result =
                screeningService.getTopCandidates(
                        jobId, minScore, page, size,
                        requesterEmail, role);
        return ResponseEntity.ok(
                ApiResponse.success("Top candidates", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getByApplication(
            Long applicationId,
            String requesterEmail,
            String role) {

        log.info("GET /api/screening/application/{} by: {}",
                applicationId, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        ScreeningResultResponse result =
                screeningService.getByApplicationId(
                        applicationId, requesterEmail, role);
        return ResponseEntity.ok(
                ApiResponse.success("Screening result", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getByStatus(
            Long jobId,
            ScreeningResult.ScreeningStatus status,
            String requesterEmail,
            String role,
            int page,
            int size) {

        log.info("GET /api/screening/status/{} status:{} by: {}",
                jobId, status, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> result =
                screeningService.getByStatus(
                        jobId, status, page, size,
                        requesterEmail, role);
        return ResponseEntity.ok(
                ApiResponse.success("Candidates by status", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getSummary(
            Long jobId,
            String requesterEmail,
            String role) {

        log.info("GET /api/screening/summary/{} by: {}",
                jobId, requesterEmail);

        if (isNotAllowedRole(role)) return forbiddenResponse();

        long total = screeningService.countByJobId(
                jobId, requesterEmail, role);
        Page<ScreeningResultResponse> excellent =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.EXCELLENT,
                        0, 100, requesterEmail, role);
        Page<ScreeningResultResponse> good =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.GOOD,
                        0, 100, requesterEmail, role);
        Page<ScreeningResultResponse> average =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.AVERAGE,
                        0, 100, requesterEmail, role);
        Page<ScreeningResultResponse> poor =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.POOR,
                        0, 100, requesterEmail, role);

        Map<String, Object> summary = new HashMap<>();
        summary.put("jobId", jobId);
        summary.put("totalScreened", total);
        summary.put("excellent", excellent.getTotalElements());
        summary.put("good", good.getTotalElements());
        summary.put("average", average.getTotalElements());
        summary.put("poor", poor.getTotalElements());

        return ResponseEntity.ok(
                ApiResponse.success("Screening summary", summary));
    }
}
