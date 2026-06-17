package com.zaphire2.screeningservice.client;

import com.zaphire2.screeningservice.dto.ApiResponse;
import com.zaphire2.screeningservice.dto.ApplicationResponse;
import com.zaphire2.screeningservice.dto.UpdateStatusRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "application-service", path = "/api/applications")
public interface ApplicationServiceClient {

    @GetMapping("/{id}")
    ApiResponse<ApplicationResponse> getApplicationById(
            @PathVariable Long id,
            @RequestHeader("X-Auth-User") String username,
            @RequestHeader("X-Auth-Role") String role);

    @PatchMapping("/{id}/status")
    ApiResponse<ApplicationResponse> updateApplicationStatus(
            @PathVariable Long id,
            @RequestBody UpdateStatusRequest request,
            @RequestHeader("X-Auth-User") String username,
            @RequestHeader("X-Auth-Role") String role);
}
