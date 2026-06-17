package com.zaphire2.applicationservice.client;

import com.zaphire2.applicationservice.dto.ApiResponse;
import com.zaphire2.applicationservice.dto.JobResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "job-service", path = "/api/jobs")
public interface JobServiceClient {

    @GetMapping("/{jobId}")
    ApiResponse<JobResponse> getJobById(
            @PathVariable Long jobId,
            @RequestHeader("X-Auth-User") String username,
            @RequestHeader("X-Auth-Role") String role);
}