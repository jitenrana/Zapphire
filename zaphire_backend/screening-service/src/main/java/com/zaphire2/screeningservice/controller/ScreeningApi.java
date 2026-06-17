package com.zaphire2.screeningservice.controller;

import com.zaphire2.screeningservice.dto.ApiResponse;
import com.zaphire2.screeningservice.entity.ScreeningResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RequestMapping("/api/screening")
@Tag(name = "Screening API", description = "Resume screening and ranking APIs — Admin only")
public interface ScreeningApi {

    @PostMapping("/screen/{applicationId}")
    @Operation(summary = "Screen resume for an application — Admin only")
    ResponseEntity<ApiResponse<?>> screenResume(
            @PathVariable Long applicationId,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role);

    @PostMapping("/screen-all/{jobId}")
    @Operation(summary = "Screen all applications for a job — Admin only")
    ResponseEntity<ApiResponse<?>> screenAll(
            @PathVariable Long jobId,
            @RequestBody List<Long> applicationIds,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/ranked/{jobId}")
    @Operation(summary = "Get candidates ranked by score — Admin only")
    ResponseEntity<ApiResponse<?>> getRanked(
            @PathVariable Long jobId,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/top/{jobId}")
    @Operation(summary = "Get top candidates above score — Admin only")
    ResponseEntity<ApiResponse<?>> getTop(
            @PathVariable Long jobId,
            @RequestParam(defaultValue = "60.0") Double minScore,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/application/{applicationId}")
    @Operation(summary = "Get screening result by application — Admin only")
    ResponseEntity<ApiResponse<?>> getByApplication(
            @PathVariable Long applicationId,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role);

    @GetMapping("/status/{jobId}")
    @Operation(summary = "Filter by screening status — Admin only")
    ResponseEntity<ApiResponse<?>> getByStatus(
            @PathVariable Long jobId,
            @RequestParam ScreeningResult.ScreeningStatus status,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size);

    @GetMapping("/summary/{jobId}")
    @Operation(summary = "Get screening summary for a job — Admin only")
    ResponseEntity<ApiResponse<?>> getSummary(
            @PathVariable Long jobId,
            @RequestHeader("X-Auth-User") String adminEmail,
            @RequestHeader("X-Auth-Role") String role);
}
