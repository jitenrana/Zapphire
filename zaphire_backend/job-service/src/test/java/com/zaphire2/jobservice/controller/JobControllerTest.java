package com.zaphire2.jobservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.WorkMode;
import com.zaphire2.jobservice.exception.GlobalExceptionHandler;
import com.zaphire2.jobservice.exception.JobNotFoundException;
import com.zaphire2.jobservice.exception.UnauthorizedActionException;
import com.zaphire2.jobservice.service.JobService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(JobController.class)
@Import(GlobalExceptionHandler.class)
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JobService jobService;

    @Autowired
    private ObjectMapper objectMapper;

    private JobPostingResponse mockResponse;
    private JobPostingRequest mockRequest;

    @BeforeEach
    void setUp() {
        mockResponse = JobPostingResponse.builder()
                .id(1L)
                .title("Java Developer")
                .summary("Build backend hiring workflows")
                .description("Spring Boot required")
                .companyName("ZapHire")
                .location("Hyderabad")
                .department("Engineering")
                .requiredSkills("Java, Spring Boot")
                .preferredSkills("Docker, AWS")
                .experienceRequired(2)
                .employmentType(EmploymentType.FULL_TIME)
                .workMode(WorkMode.HYBRID)
                .status(JobStatus.OPEN)
                .postedBy("admin@zaphire.com")
                .createdAt(LocalDateTime.now())
                .build();

        mockRequest = new JobPostingRequest();
        mockRequest.setTitle("Java Developer");
        mockRequest.setSummary("Build backend hiring workflows");
        mockRequest.setDescription("Spring Boot required");
        mockRequest.setCompanyName("ZapHire");
        mockRequest.setLocation("Hyderabad");
        mockRequest.setDepartment("Engineering");
        mockRequest.setRequiredSkills("Java, Spring Boot");
        mockRequest.setPreferredSkills("Docker, AWS");
        mockRequest.setExperienceRequired(2);
        mockRequest.setEmploymentType(EmploymentType.FULL_TIME);
        mockRequest.setWorkMode(WorkMode.HYBRID);
        mockRequest.setStatus(JobStatus.OPEN);
    }

    @Test
    void createJob_Returns201_WhenSuccess() throws Exception {
        when(jobService.createJob(any(), anyString(), anyString()))
                .thenReturn(mockResponse);

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(mockRequest))
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title")
                        .value("Java Developer"));
    }

    @Test
    void createJob_Returns400_WhenRequestInvalid() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createJob_Returns403_WhenNotAdmin() throws Exception {
        when(jobService.createJob(any(), anyString(), anyString()))
                .thenThrow(new UnauthorizedActionException(
                        "Only admins can post jobs"));

        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper
                                .writeValueAsString(mockRequest))
                        .header("X-Auth-User", "user@test.com")
                        .header("X-Auth-Role", "JOB_SEEKER"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllOpenJobs_Returns200_WithPagination() throws Exception {
        when(jobService.getAllOpenJobs(
                anyInt(), anyInt(), anyString()))
                .thenReturn(new PageImpl<>(List.of(mockResponse)));

        mockMvc.perform(get("/api/jobs")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getJobById_Returns200_WhenJobExists() throws Exception {
        when(jobService.getJobById(1L)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/jobs/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void getJobById_Returns404_WhenJobNotFound() throws Exception {
        when(jobService.getJobById(99L))
                .thenThrow(new JobNotFoundException(
                        "Job not found with ID: 99"));

        mockMvc.perform(get("/api/jobs/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchJobs_Returns200_WithResults() throws Exception {
        when(jobService.searchJobs(
                anyString(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(mockResponse)));

        mockMvc.perform(get("/api/jobs/search")
                        .param("keyword", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void closeJob_Returns200_WhenAdmin() throws Exception {
        when(jobService.closeJob(anyLong(),
                anyString(), anyString()))
                .thenReturn(com.zaphire2.jobservice.dto
                        .ApiResponse.success(
                                "Job closed successfully", null));

        mockMvc.perform(patch("/api/jobs/1/close")
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void deleteJob_Returns200_WhenAdmin() throws Exception {
        when(jobService.deleteJob(anyLong(),
                anyString(), anyString()))
                .thenReturn(com.zaphire2.jobservice.dto
                        .ApiResponse.success(
                                "Job deleted successfully", null));

        mockMvc.perform(delete("/api/jobs/1")
                        .header("X-Auth-User", "admin@zaphire.com")
                        .header("X-Auth-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
