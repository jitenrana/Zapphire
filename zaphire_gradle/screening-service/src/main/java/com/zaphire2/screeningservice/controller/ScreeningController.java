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

    // ─── Reusable admin check ─────────────────────────────────────────
    private boolean isNotAdmin(String role) {
        return !"ADMIN".equals(role);
    }

    private ResponseEntity<ApiResponse<?>> forbiddenResponse() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error(
                        "Access denied. Only admins can access " +
                                "screening results."));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> screenResume(
            Long applicationId,
            String adminEmail,
            String role) {

        log.info("POST /api/screening/screen/{} by: {}",
                applicationId, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        ScreeningResultResponse result =
                screeningService.screenResume(applicationId, adminEmail);
        return ResponseEntity.ok(
                ApiResponse.success("Screening completed", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> screenAll(
            Long jobId,
            List<Long> applicationIds,
            String adminEmail,
            String role,
            int page,
            int size) {

        log.info("POST /api/screening/screen-all/{} by: {}",
                jobId, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> results =
                screeningService.screenAllForJob(
                        jobId, applicationIds, adminEmail, page, size);
        return ResponseEntity.ok(ApiResponse.success(
                "Screening completed. Results ranked by score.",
                results));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getRanked(
            Long jobId,
            String adminEmail,
            String role,
            int page,
            int size) {

        log.info("GET /api/screening/ranked/{} by: {}",
                jobId, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> result =
                screeningService.getRankedCandidates(
                        jobId, page, size, role);
        return ResponseEntity.ok(
                ApiResponse.success("Ranked candidates", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getTop(
            Long jobId,
            Double minScore,
            String adminEmail,
            String role,
            int page,
            int size) {

        log.info("GET /api/screening/top/{} minScore:{} by: {}",
                jobId, minScore, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> result =
                screeningService.getTopCandidates(
                        jobId, minScore, page, size, role);
        return ResponseEntity.ok(
                ApiResponse.success("Top candidates", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getByApplication(
            Long applicationId,
            String adminEmail,
            String role) {

        log.info("GET /api/screening/application/{} by: {}",
                applicationId, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        ScreeningResultResponse result =
                screeningService.getByApplicationId(applicationId, role);
        return ResponseEntity.ok(
                ApiResponse.success("Screening result", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getByStatus(
            Long jobId,
            ScreeningResult.ScreeningStatus status,
            String adminEmail,
            String role,
            int page,
            int size) {

        log.info("GET /api/screening/status/{} status:{} by: {}",
                jobId, status, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        Page<ScreeningResultResponse> result =
                screeningService.getByStatus(
                        jobId, status, page, size, role);
        return ResponseEntity.ok(
                ApiResponse.success("Candidates by status", result));
    }

    @Override
    public ResponseEntity<ApiResponse<?>> getSummary(
            Long jobId,
            String adminEmail,
            String role) {

        log.info("GET /api/screening/summary/{} by: {}",
                jobId, adminEmail);

        if (isNotAdmin(role)) return forbiddenResponse();

        long total = screeningService.countByJobId(jobId);
        Page<ScreeningResultResponse> excellent =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.EXCELLENT,
                        0, 100, role);
        Page<ScreeningResultResponse> good =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.GOOD,
                        0, 100, role);
        Page<ScreeningResultResponse> average =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.AVERAGE,
                        0, 100, role);
        Page<ScreeningResultResponse> poor =
                screeningService.getByStatus(jobId,
                        ScreeningResult.ScreeningStatus.POOR,
                        0, 100, role);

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