package com.zaphire2.screeningservice.service;

import com.zaphire2.screeningservice.client.ApplicationServiceClient;
import com.zaphire2.screeningservice.client.JobServiceClient;
import com.zaphire2.screeningservice.dto.ApiResponse;
import com.zaphire2.screeningservice.dto.ApplicationResponse;
import com.zaphire2.screeningservice.dto.JobResponse;
import com.zaphire2.screeningservice.dto.ScreeningResultResponse;
import com.zaphire2.screeningservice.dto.UpdateStatusRequest;
import com.zaphire2.screeningservice.entity.ScreeningResult;
import com.zaphire2.screeningservice.exception.ScreeningException;
import com.zaphire2.screeningservice.repository.ScreeningResultRepository;
import com.zaphire2.screeningservice.service.impl.ResumeScreeningServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    private ResumeScreeningServiceImpl screeningService;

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
                .resumeUrl("https://bucket.s3.amazonaws.com/resumes/test.pdf")
                .resumeFileName("test.pdf")
                .skillsScore(40.0)
                .preferredSkillsScore(10.0)
                .experienceScore(20.0)
                .keywordsScore(15.0)
                .totalScore(85.0)
                .matchedSkills("java, spring boot")
                .matchedKeywords("docker, aws")
                .extractedExperience(3)
                .jobRequiredSkills("Java, Spring Boot, MySQL")
                .jobRequiredExperience(2)
                .recommendation("Strong fit")
                .screeningStatus(ScreeningResult.ScreeningStatus.EXCELLENT)
                .screenedAt(LocalDateTime.now())
                .build();

        mockApplication = new ApplicationResponse();
        mockApplication.setId(1L);
        mockApplication.setJobId(1L);
        mockApplication.setApplicantEmail("diya@gmail.com");
        mockApplication.setApplicantName("Diya");
        mockApplication.setResumeUrl("https://bucket.s3.amazonaws.com/resumes/test.pdf");
        mockApplication.setResumeFileName("test.pdf");
        mockApplication.setTotalExperience(3);
        mockApplication.setSkills("Java, Spring Boot");

        mockJob = new JobResponse();
        mockJob.setId(1L);
        mockJob.setTitle("Java Developer");
        mockJob.setRequiredSkills("Java, Spring Boot, MySQL");
        mockJob.setPreferredSkills("Docker, AWS");
        mockJob.setExperienceRequired(2);
        mockJob.setStatus("OPEN");
        mockJob.setPostedBy("recruiter@company.com");
    }

    @Test
    void screenResume_ReturnsExistingResult_WhenAlreadyScreened() {
        when(screeningResultRepository.existsByApplicationId(1L)).thenReturn(true);
        when(screeningResultRepository.findByApplicationId(1L))
                .thenReturn(Optional.of(mockResult));

        ScreeningResultResponse result = screeningService.screenResume(
                1L, "recruiter@company.com", "RECRUITER");

        assertEquals(85.0, result.getTotalScore());
        verify(applicationServiceClient, never())
                .getApplicationById(any(Long.class), any(String.class), any(String.class));
    }

    @Test
    void screenResume_SavesScreeningAndSyncsApplicationStatus() {
        ResponseInputStream<GetObjectResponse> stream = mock(ResponseInputStream.class);

        when(screeningResultRepository.existsByApplicationId(1L)).thenReturn(false);
        when(applicationServiceClient.getApplicationById(
                1L, "recruiter@company.com", "RECRUITER"))
                .thenReturn(ApiResponse.success("ok", mockApplication));
        when(jobServiceClient.getJobById(
                1L, "recruiter@company.com", "RECRUITER"))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(stream);
        when(textExtractor.extractText(any())).thenReturn(
                "java spring boot mysql docker aws 3 years of experience");
        when(screeningResultRepository.save(any(ScreeningResult.class)))
                .thenAnswer(invocation -> {
                    ScreeningResult result = invocation.getArgument(0);
                    result.setId(1L);
                    return result;
                });
        when(applicationServiceClient.updateApplicationStatus(
                eq(1L), any(UpdateStatusRequest.class),
                eq("recruiter@company.com"), eq("RECRUITER")))
                .thenReturn(ApiResponse.success("updated", mockApplication));

        ScreeningResultResponse result = screeningService.screenResume(
                1L, "recruiter@company.com", "RECRUITER");

        assertNotNull(result);
        assertTrue(result.getTotalScore() > 0);
        verify(screeningResultRepository, times(1)).save(any(ScreeningResult.class));
        verify(applicationServiceClient, times(1)).updateApplicationStatus(
                eq(1L), any(UpdateStatusRequest.class),
                eq("recruiter@company.com"), eq("RECRUITER"));
    }

    @Test
    void getRankedCandidates_RejectsJobSeekers() {
        when(jobServiceClient.getJobById(
                1L, "diya@gmail.com", "JOB_SEEKER"))
                .thenReturn(ApiResponse.success("ok", mockJob));

        assertThrows(ScreeningException.class, () ->
                screeningService.getRankedCandidates(
                        1L, 0, 10, "diya@gmail.com", "JOB_SEEKER"));
    }

    @Test
    void getByApplicationId_ReturnsResult_ForAdmin() {
        when(applicationServiceClient.getApplicationById(
                1L, "admin@zaphire.com", "ADMIN"))
                .thenReturn(ApiResponse.success("ok", mockApplication));
        when(jobServiceClient.getJobById(
                1L, "admin@zaphire.com", "ADMIN"))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(screeningResultRepository.findByApplicationId(1L))
                .thenReturn(Optional.of(mockResult));

        ScreeningResultResponse result = screeningService.getByApplicationId(
                1L, "admin@zaphire.com", "ADMIN");

        assertEquals("diya@gmail.com", result.getApplicantEmail());
        assertEquals(ScreeningResult.ScreeningStatus.EXCELLENT,
                result.getScreeningStatus());
    }

    @Test
    void countByJobId_ReturnsCount_ForOwningRecruiter() {
        when(jobServiceClient.getJobById(
                1L, "recruiter@company.com", "RECRUITER"))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(screeningResultRepository.countByJobId(1L)).thenReturn(5L);

        long count = screeningService.countByJobId(
                1L, "recruiter@company.com", "RECRUITER");

        assertEquals(5L, count);
    }
}
