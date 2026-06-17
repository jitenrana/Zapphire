package com.zaphire2.applicationservice.service;

import com.zaphire2.applicationservice.client.JobServiceClient;
import com.zaphire2.applicationservice.dto.ApiResponse;
import com.zaphire2.applicationservice.dto.ApplicationResponse;
import com.zaphire2.applicationservice.dto.ApplyRequest;
import com.zaphire2.applicationservice.dto.JobResponse;
import com.zaphire2.applicationservice.dto.UpdateStatusRequest;
import com.zaphire2.applicationservice.entity.Application;
import com.zaphire2.applicationservice.entity.ApplicationActivity;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import com.zaphire2.applicationservice.exception.UnauthorizedActionException;
import com.zaphire2.applicationservice.repository.ApplicationActivityRepository;
import com.zaphire2.applicationservice.repository.ApplicationRepository;
import com.zaphire2.applicationservice.repository.InterviewScheduleRepository;
import com.zaphire2.applicationservice.repository.SavedJobRepository;
import com.zaphire2.applicationservice.service.impl.ApplicationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private ApplicationActivityRepository activityRepository;

    @Mock
    private InterviewScheduleRepository interviewRepository;

    @Mock
    private SavedJobRepository savedJobRepository;

    @Mock
    private JobServiceClient jobServiceClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private ApplicationServiceImpl applicationService;

    private Application mockApplication;
    private ApplyRequest mockRequest;
    private JobResponse mockJob;

    @BeforeEach
    void setUp() {
        mockApplication = Application.builder()
                .id(1L)
                .jobId(1L)
                .jobTitle("Java Developer")
                .companyName("ZapHire")
                .recruiterEmail("recruiter@company.com")
                .applicantEmail("diya@gmail.com")
                .applicantName("Diya")
                .mobileNumber("9876543210")
                .city("Hyderabad")
                .totalExperience(2)
                .skills("Java, Spring Boot")
                .status(ApplicationStatus.APPLIED)
                .appliedAt(LocalDateTime.now())
                .lastStageChangedAt(LocalDateTime.now())
                .build();

        mockRequest = new ApplyRequest();
        mockRequest.setJobId(1L);
        mockRequest.setApplicantName("Diya");
        mockRequest.setMobileNumber("9876543210");
        mockRequest.setCity("Hyderabad");
        mockRequest.setTotalExperience(2);
        mockRequest.setSkills("Java, Spring Boot");
        mockRequest.setCoverLetter("I am interested");

        mockJob = new JobResponse();
        mockJob.setId(1L);
        mockJob.setTitle("Java Developer");
        mockJob.setCompanyName("ZapHire");
        mockJob.setPostedBy("recruiter@company.com");
        mockJob.setStatus("OPEN");
        mockJob.setLocation("Hyderabad");
        mockJob.setDepartment("Engineering");
    }

    @Test
    void applyForJobWithResume_CreatesApplicationAndPublishesEvent() {
        when(applicationRepository.findByJobIdAndApplicantEmail(
                1L, "diya@gmail.com")).thenReturn(Optional.empty());
        when(jobServiceClient.getJobById(
                1L, "diya@gmail.com", "JOB_SEEKER"))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> {
                    Application application = invocation.getArgument(0);
                    application.setId(1L);
                    return application;
                });
        when(activityRepository.save(any(ApplicationActivity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationResponse response = applicationService.applyForJobWithResume(
                mockRequest, null, "diya@gmail.com");

        assertNotNull(response);
        assertEquals("Java Developer", response.getJobTitle());
        assertEquals("ZapHire", response.getCompanyName());
        assertEquals("recruiter@company.com", response.getRecruiterEmail());
        assertEquals(ApplicationStatus.APPLIED, response.getStatus());
        verify(applicationRepository, times(1)).save(any(Application.class));
        verify(activityRepository, times(1)).save(any(ApplicationActivity.class));
        verify(rabbitTemplate, times(1))
                .convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void getApplicationsByJob_ThrowsException_ForJobSeeker() {
        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.getApplicationsByJob(
                        1L, "diya@gmail.com", "JOB_SEEKER", 0, 10));

        verify(applicationRepository, never())
                .findByJobId(any(Long.class), any(Pageable.class));
    }

    @Test
    void getApplicationsByJob_ReturnsResults_ForOwningRecruiter() {
        when(jobServiceClient.getJobById(
                1L, "recruiter@company.com", "RECRUITER"))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(applicationRepository.findByJobId(
                eq(1L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(mockApplication)));

        Page<ApplicationResponse> result = applicationService.getApplicationsByJob(
                1L, "recruiter@company.com", "RECRUITER", 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("diya@gmail.com", result.getContent().get(0).getApplicantEmail());
    }

    @Test
    void updateApplicationStatus_UpdatesStatusAndScreeningScore() {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(ApplicationStatus.SHORTLISTED);
        request.setAdminRemarks("Great profile");
        request.setScreeningScore(87.5);

        when(applicationRepository.findById(1L)).thenReturn(Optional.of(mockApplication));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(activityRepository.save(any(ApplicationActivity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApplicationResponse response = applicationService.updateApplicationStatus(
                1L, request, "recruiter@company.com", "RECRUITER");

        assertEquals(ApplicationStatus.SHORTLISTED, response.getStatus());
        assertEquals(87.5, response.getScreeningScore());
        verify(applicationRepository, times(1)).save(any(Application.class));
        verify(rabbitTemplate, times(1))
                .convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void withdrawApplication_MarksRecordAsWithdrawn() {
        when(applicationRepository.findByIdAndApplicantEmail(
                1L, "diya@gmail.com")).thenReturn(Optional.of(mockApplication));
        when(applicationRepository.save(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(activityRepository.save(any(ApplicationActivity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ApiResponse<Void> response =
                applicationService.withdrawApplication(1L, "diya@gmail.com");

        assertTrue(response.isSuccess());
        assertEquals(ApplicationStatus.WITHDRAWN, mockApplication.getStatus());
        verify(applicationRepository, times(1)).save(any(Application.class));
    }

    @Test
    void countApplicationsByJob_ReturnsCount_ForAdmin() {
        when(applicationRepository.countByJobId(1L)).thenReturn(5L);

        long count = applicationService.countApplicationsByJob(
                1L, "admin@zaphire.com", "ADMIN");

        assertEquals(5L, count);
    }
}
