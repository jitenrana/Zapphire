package com.zaphire2.screeningservice.service;

import com.zaphire2.screeningservice.client.ApplicationServiceClient;
import com.zaphire2.screeningservice.client.JobServiceClient;
import com.zaphire2.screeningservice.dto.*;
import com.zaphire2.screeningservice.entity.ScreeningResult;
import com.zaphire2.screeningservice.exception.ResourceNotFoundException;
import com.zaphire2.screeningservice.exception.ScreeningException;
import com.zaphire2.screeningservice.repository.ScreeningResultRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import software.amazon.awssdk.services.s3.S3Client;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeScreeningServiceTest {

    @Mock
    private ScreeningResultRepository screeningResultRepository;

    @Mock
    private ApplicationServiceClient applicationServiceClient;

    @Mock
    private JobServiceClient jobServiceClient;

    @Mock
    private ResumeTextExtractor textExtractor;

    @Mock
    private S3Client s3Client;

    @InjectMocks
    private ResumeScreeningService screeningService;

    private ScreeningResult mockResult;
    private ApplicationResponse mockApplication;
    private JobResponse mockJob;

    @BeforeEach
    void setUp() {
        mockResult = ScreeningResult.builder()
                .id(1L)
                .applicationId(1L)
                .jobId(1L)
                .applicantEmail("diya@gmail.com")
                .applicantName("Diya")
                .resumeUrl("https://bucket.s3.amazonaws.com/" +
                        "resumes/test.pdf")
                .resumeFileName("test.pdf")
                .skillsScore(40.0)
                .experienceScore(25.0)
                .keywordsScore(15.0)
                .totalScore(80.0)
                .matchedSkills("Java, Spring Boot")
                .matchedKeywords("microservices, docker")
                .extractedExperience(2)
                .jobRequiredSkills("Java, Spring Boot, MySQL")
                .jobRequiredExperience(2)
                .screeningStatus(
                        ScreeningResult.ScreeningStatus.EXCELLENT)
                .screenedAt(LocalDateTime.now())
                .build();

        mockApplication = new ApplicationResponse();
        mockApplication.setId(1L);
        mockApplication.setJobId(1L);
        mockApplication.setApplicantEmail("diya@gmail.com");
        mockApplication.setApplicantName("Diya");
        mockApplication.setResumeUrl(
                "https://bucket.s3.amazonaws.com/resumes/test.pdf");
        mockApplication.setResumeFileName("test.pdf");
        mockApplication.setTotalExperience(2);
        mockApplication.setSkills("Java, Spring Boot");

        mockJob = new JobResponse();
        mockJob.setId(1L);
        mockJob.setTitle("Java Developer");
        mockJob.setRequiredSkills("Java, Spring Boot, MySQL");
        mockJob.setExperienceRequired(2);
        mockJob.setStatus("OPEN");
    }

    // ─── screenResume tests ──────────────────────────────────────────
    @Test
    void screenResume_ReturnsExisting_WhenAlreadyScreened() {
        when(screeningResultRepository
                .existsByApplicationId(1L)).thenReturn(true);
        when(screeningResultRepository
                .findByApplicationId(1L))
                .thenReturn(Optional.of(mockResult));

        ScreeningResultResponse result =
                screeningService.screenResume(
                        1L, "admin@zaphire.com");

        assertNotNull(result);
        assertEquals(80.0, result.getTotalScore());
        verify(applicationServiceClient, never())
                .getApplicationById(any(), any(), any());
        verify(screeningResultRepository, never()).save(any());
    }

    @Test
    void screenResume_ThrowsException_WhenApplicationNull() {
        when(screeningResultRepository
                .existsByApplicationId(1L)).thenReturn(false);
        when(applicationServiceClient
                .getApplicationById(anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", null));

        assertThrows(ResourceNotFoundException.class, () ->
                screeningService.screenResume(
                        1L, "admin@zaphire.com"));
    }

    @Test
    void screenResume_ThrowsException_WhenNoResumeUrl() {
        mockApplication.setResumeUrl(null);
        when(screeningResultRepository
                .existsByApplicationId(1L)).thenReturn(false);
        when(applicationServiceClient
                .getApplicationById(anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockApplication));

        assertThrows(ScreeningException.class, () ->
                screeningService.screenResume(
                        1L, "admin@zaphire.com"));
    }

    @Test
    void screenResume_ThrowsException_WhenJobNull() {
        when(screeningResultRepository
                .existsByApplicationId(1L)).thenReturn(false);
        when(applicationServiceClient
                .getApplicationById(anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockApplication));
        when(jobServiceClient
                .getJobById(anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", null));

        assertThrows(ResourceNotFoundException.class, () ->
                screeningService.screenResume(
                        1L, "admin@zaphire.com"));
    }

    // ─── getRankedCandidates tests ───────────────────────────────────
    @Test
    void getRankedCandidates_Success_WhenAdmin() {
        Page<ScreeningResult> mockPage =
                new PageImpl<>(List.of(mockResult));
        when(screeningResultRepository
                .findByJobIdOrderByTotalScoreDesc(
                        anyLong(), any(Pageable.class)))
                .thenReturn(mockPage);

        Page<ScreeningResultResponse> result =
                screeningService.getRankedCandidates(
                        1L, 0, 10, "ADMIN");

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(80.0,
                result.getContent().get(0).getTotalScore());
    }

    @Test
    void getRankedCandidates_ThrowsException_WhenNotAdmin() {
        assertThrows(ScreeningException.class, () ->
                screeningService.getRankedCandidates(
                        1L, 0, 10, "JOB_SEEKER"));
    }

    // ─── getTopCandidates tests ──────────────────────────────────────
    @Test
    void getTopCandidates_Success_WhenAdmin() {
        Page<ScreeningResult> mockPage =
                new PageImpl<>(List.of(mockResult));
        when(screeningResultRepository
                .findTopCandidates(anyLong(), anyDouble(),
                        any(Pageable.class)))
                .thenReturn(mockPage);

        Page<ScreeningResultResponse> result =
                screeningService.getTopCandidates(
                        1L, 60.0, 0, 10, "ADMIN");

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertTrue(result.getContent().get(0)
                .getTotalScore() >= 60.0);
    }

    @Test
    void getTopCandidates_ThrowsException_WhenNotAdmin() {
        assertThrows(ScreeningException.class, () ->
                screeningService.getTopCandidates(
                        1L, 60.0, 0, 10, "JOB_SEEKER"));
    }

    // ─── getByApplicationId tests ────────────────────────────────────
    @Test
    void getByApplicationId_Success_WhenAdmin() {
        when(screeningResultRepository.findByApplicationId(1L))
                .thenReturn(Optional.of(mockResult));

        ScreeningResultResponse result =
                screeningService.getByApplicationId(1L, "ADMIN");

        assertNotNull(result);
        assertEquals("diya@gmail.com", result.getApplicantEmail());
        assertEquals(80.0, result.getTotalScore());
    }

    @Test
    void getByApplicationId_ThrowsException_WhenNotFound() {
        when(screeningResultRepository.findByApplicationId(99L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () ->
                screeningService.getByApplicationId(99L, "ADMIN"));
    }

    @Test
    void getByApplicationId_ThrowsException_WhenNotAdmin() {
        assertThrows(ScreeningException.class, () ->
                screeningService.getByApplicationId(
                        1L, "JOB_SEEKER"));
    }

    // ─── getByStatus tests ───────────────────────────────────────────
    @Test
    void getByStatus_Success_WhenAdmin() {
        Page<ScreeningResult> mockPage =
                new PageImpl<>(List.of(mockResult));
        when(screeningResultRepository
                .findByJobIdAndScreeningStatus(
                        anyLong(), any(), any(Pageable.class)))
                .thenReturn(mockPage);

        Page<ScreeningResultResponse> result =
                screeningService.getByStatus(
                        1L,
                        ScreeningResult.ScreeningStatus.EXCELLENT,
                        0, 10, "ADMIN");

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(ScreeningResult.ScreeningStatus.EXCELLENT,
                result.getContent().get(0).getScreeningStatus());
    }

    @Test
    void getByStatus_ThrowsException_WhenNotAdmin() {
        assertThrows(ScreeningException.class, () ->
                screeningService.getByStatus(
                        1L,
                        ScreeningResult.ScreeningStatus.EXCELLENT,
                        0, 10, "JOB_SEEKER"));
    }

    // ─── countByJobId tests ──────────────────────────────────────────
    @Test
    void countByJobId_ReturnsCorrectCount() {
        when(screeningResultRepository.countByJobId(1L))
                .thenReturn(5L);

        long count = screeningService.countByJobId(1L);

        assertEquals(5L, count);
        verify(screeningResultRepository, times(1))
                .countByJobId(1L);
    }

    // ─── Status determination tests ──────────────────────────────────
    @Test
    void screeningStatus_IsExcellent_WhenScoreAbove80() {
        assertEquals(
                ScreeningResult.ScreeningStatus.EXCELLENT,
                mockResult.getScreeningStatus());
    }

    @Test
    void screeningStatus_IsGood_WhenScoreBetween60And79() {
        mockResult.setTotalScore(70.0);
        mockResult.setScreeningStatus(
                ScreeningResult.ScreeningStatus.GOOD);
        assertEquals(
                ScreeningResult.ScreeningStatus.GOOD,
                mockResult.getScreeningStatus());
    }

    @Test
    void screeningStatus_IsAverage_WhenScoreBetween40And59() {
        mockResult.setTotalScore(50.0);
        mockResult.setScreeningStatus(
                ScreeningResult.ScreeningStatus.AVERAGE);
        assertEquals(
                ScreeningResult.ScreeningStatus.AVERAGE,
                mockResult.getScreeningStatus());
    }

    @Test
    void screeningStatus_IsPoor_WhenScoreBelow40() {
        mockResult.setTotalScore(30.0);
        mockResult.setScreeningStatus(
                ScreeningResult.ScreeningStatus.POOR);
        assertEquals(
                ScreeningResult.ScreeningStatus.POOR,
                mockResult.getScreeningStatus());
    }
}