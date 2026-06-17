package com.zaphire2.applicationservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import com.zaphire2.applicationservice.exception.*;
import com.zaphire2.applicationservice.service.ApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ApplicationController.class)
@Import(GlobalExceptionHandler.class)
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApplicationService applicationService;

    @Autowired
    private ObjectMapper objectMapper;

    private ApplicationResponse mockResponse;

    @BeforeEach
    void setUp() {
        mockResponse = ApplicationResponse.builder()
                .id(1L)
                .jobId(1L)
                .jobTitle("Java Developer")
                .applicantEmail("diya@gmail.com")
                .applicantName("Diya")
                .mobileNumber("9876543210")
                .city("Hyderabad")
                .status(ApplicationStatus.APPLIED)
                .appliedAt(LocalDateTime.now())
                .build();
    }

    // Helper to build the base multipart request with required params
    private MockHttpServletRequestBuilder baseApplyRequest() {
        return multipart("/api/applications/apply")
                .param("jobId", "1")
                .param("applicantName", "Diya")
                .param("mobileNumber", "9876543210")
                .param("totalExperience", "2")
                .param("skills", "Java, Spring Boot");
    }

    @Test
    void applyForJob_Returns201_WhenSuccess() throws Exception {
        when(applicationService.applyForJobWithResume(
                any(), any(), anyString()))
                .thenReturn(mockResponse);

        mockMvc.perform(baseApplyRequest()
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.jobTitle")
                        .value("Java Developer"));
    }

    @Test
    void applyForJob_Returns201_WithResume() throws Exception {
        MockMultipartFile resume = new MockMultipartFile(
                "resume", "resume.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "dummy pdf content".getBytes());

        when(applicationService.applyForJobWithResume(
                any(), any(), anyString()))
                .thenReturn(mockResponse);

        mockMvc.perform(multipart("/api/applications/apply")
                        .file(resume)
                        .param("jobId", "1")
                        .param("applicantName", "Diya")
                        .param("mobileNumber", "9876543210")
                        .param("totalExperience", "2")
                        .param("skills", "Java, Spring Boot")
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void applyForJob_Returns403_WhenNotJobSeeker() throws Exception {
        mockMvc.perform(baseApplyRequest()
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isForbidden());
    }

    @Test
    void applyForJob_Returns409_WhenDuplicate() throws Exception {
        when(applicationService.applyForJobWithResume(
                any(), any(), anyString()))
                .thenThrow(new DuplicateApplicationException(
                        "Already applied"));

        mockMvc.perform(baseApplyRequest()
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isConflict());
    }

    @Test
    void applyForJob_Returns400_WhenJobClosed() throws Exception {
        when(applicationService.applyForJobWithResume(
                any(), any(), anyString()))
                .thenThrow(new JobNotOpenException(
                        "Job is not open"));

        mockMvc.perform(baseApplyRequest()
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyApplications_Returns200_WithPagination()
            throws Exception {
        when(applicationService.getMyApplications(
                anyString(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(
                        List.of(mockResponse)));

        mockMvc.perform(get("/api/applications/my-applications")
                        .header("X-Auth-User", "diya@gmail.com")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getApplicationsByJob_Returns200_WhenAdmin()
            throws Exception {
        when(applicationService.getApplicationsByJob(
                anyLong(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(
                        List.of(mockResponse)));

        mockMvc.perform(get("/api/applications/job/1")
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getApplicationsByJob_Returns403_WhenNotAdmin()
            throws Exception {
        when(applicationService.getApplicationsByJob(
                anyLong(), anyString(), anyString(), anyInt(), anyInt()))
                .thenThrow(new UnauthorizedActionException(
                        "Only recruiters and admins can view all applications"));

        mockMvc.perform(get("/api/applications/job/1")
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getApplicationById_Returns200_WhenExists()
            throws Exception {
        when(applicationService.getApplicationById(
                anyLong(), anyString(), anyString()))
                .thenReturn(mockResponse);

        mockMvc.perform(get("/api/applications/1")
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void getApplicationById_Returns404_WhenNotFound()
            throws Exception {
        when(applicationService.getApplicationById(
                anyLong(), anyString(), anyString()))
                .thenThrow(new ApplicationNotFoundException(
                        "Application not found"));

        mockMvc.perform(get("/api/applications/99")
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateStatus_Returns200_WhenAdmin() throws Exception {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(ApplicationStatus.SHORTLISTED);
        request.setAdminRemarks("Good profile");

        when(applicationService.updateApplicationStatus(
                anyLong(), any(), anyString(), anyString()))
                .thenReturn(mockResponse);

        mockMvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(request))
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void updateStatus_Returns403_WhenNotAdmin() throws Exception {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(ApplicationStatus.SHORTLISTED);

        when(applicationService.updateApplicationStatus(
                anyLong(), any(), anyString(), anyString()))
                .thenThrow(new UnauthorizedActionException(
                        "Only recruiters and admins can update status"));

        mockMvc.perform(patch("/api/applications/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(request))
                        .header("X-Auth-User", "diya@gmail.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void withdraw_Returns200_WhenSuccess() throws Exception {
        when(applicationService.withdrawApplication(
                anyLong(), anyString()))
                .thenReturn(ApiResponse.success(
                        "Application withdrawn", null));

        mockMvc.perform(delete("/api/applications/1/withdraw")
                        .header("X-Auth-User", "diya@gmail.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void countApplications_Returns200() throws Exception {
        when(applicationService.countApplicationsByJob(
                1L, "admin@zaphire.com", "ADMIN"))
                .thenReturn(5L);

        mockMvc.perform(get("/api/applications/job/1/count")
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(5));
    }
}
