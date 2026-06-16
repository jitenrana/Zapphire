package com.zaphire2.applicationservice.service;

import com.zaphire2.applicationservice.client.JobServiceClient;
import com.zaphire2.applicationservice.dto.*;
import com.zaphire2.applicationservice.entity.Application;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import com.zaphire2.applicationservice.exception.*;
import com.zaphire2.applicationservice.repository.ApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.*;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private JobServiceClient jobServiceClient;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Mock
    private FileStorageService fileStorageService;

    @InjectMocks
    private ApplicationService applicationService;

    private Application mockApplication;
    private ApplyRequest mockRequest;
    private JobResponse mockJob;

    @BeforeEach
    void setUp() {
        mockApplication = Application.builder()
                .id(1L)
                .jobId(1L)
                .jobTitle("Java Developer")
                .applicantEmail("diya@gmail.com")
                .applicantName("Diya")
                .mobileNumber("9876543210")
                .city("Hyderabad")
                .totalExperience(2)
                .skills("Java, Spring Boot")
                .status(ApplicationStatus.APPLIED)
                .appliedAt(LocalDateTime.now())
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
        mockJob.setStatus("OPEN");
        mockJob.setLocation("Hyderabad");
        mockJob.setDepartment("Engineering");
    }

    // ─── applyForJobWithResume tests ─────────────────────────────────

    @Test
    void applyForJob_Success_WhenValidRequestNoResume() {
        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(false);
        when(jobServiceClient.getJobById(
                anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(applicationRepository.save(any(Application.class)))
                .thenReturn(mockApplication);
        doNothing().when(rabbitTemplate).convertAndSend(
                anyString(), anyString(), any(Object.class));

        ApplicationResponse response = applicationService
                .applyForJobWithResume(mockRequest,
                        null, "diya@gmail.com");

        assertNotNull(response);
        assertEquals("Java Developer", response.getJobTitle());
        assertEquals("diya@gmail.com",
                response.getApplicantEmail());
        verify(applicationRepository, times(1))
                .save(any(Application.class));
    }

    @Test
    void applyForJob_Success_WhenValidRequestWithResume()
            throws IOException {
        MockMultipartFile resume = new MockMultipartFile(
                "resume", "resume.pdf",
                "application/pdf",
                "dummy content".getBytes());

        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(false);
        when(jobServiceClient.getJobById(
                anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(fileStorageService.uploadResume(
                any(MultipartFile.class), anyString()))
                .thenReturn("https://storage/resume.pdf");
        when(applicationRepository.save(any(Application.class)))
                .thenReturn(mockApplication);
        doNothing().when(rabbitTemplate).convertAndSend(
                anyString(), anyString(), any(Object.class));

        ApplicationResponse response = applicationService
                .applyForJobWithResume(mockRequest,
                        resume, "diya@gmail.com");

        assertNotNull(response);
        assertEquals("Java Developer", response.getJobTitle());
        verify(fileStorageService, times(1))
                .uploadResume(any(MultipartFile.class), anyString());
        verify(applicationRepository, times(1))
                .save(any(Application.class));
    }

    @Test
    void applyForJob_ThrowsDuplicate_WhenAlreadyApplied() {
        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(true);

        assertThrows(DuplicateApplicationException.class, () ->
                applicationService.applyForJobWithResume(
                        mockRequest, null, "diya@gmail.com"));

        verify(applicationRepository, never())
                .save(any(Application.class));
    }

    @Test
    void applyForJob_ThrowsJobNotOpen_WhenJobNull() {
        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(false);
        when(jobServiceClient.getJobById(
                anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", null));

        assertThrows(JobNotOpenException.class, () ->
                applicationService.applyForJobWithResume(
                        mockRequest, null, "diya@gmail.com"));
    }

    @Test
    void applyForJob_ThrowsJobNotOpen_WhenJobClosed() {
        mockJob.setStatus("CLOSED");
        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(false);
        when(jobServiceClient.getJobById(
                anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockJob));

        assertThrows(JobNotOpenException.class, () ->
                applicationService.applyForJobWithResume(
                        mockRequest, null, "diya@gmail.com"));

        verify(applicationRepository, never())
                .save(any(Application.class));
    }

    @Test
    void applyForJob_ThrowsRuntimeException_WhenResumeUploadFails()
            throws IOException {
        MockMultipartFile resume = new MockMultipartFile(
                "resume", "resume.pdf",
                "application/pdf",
                "dummy content".getBytes());

        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(false);
        when(jobServiceClient.getJobById(
                anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(fileStorageService.uploadResume(
                any(MultipartFile.class), anyString()))
                .thenThrow(new IOException("S3 unavailable"));

        assertThrows(RuntimeException.class, () ->
                applicationService.applyForJobWithResume(
                        mockRequest, resume, "diya@gmail.com"));

        verify(applicationRepository, never())
                .save(any(Application.class));
    }

    @Test
    void applyForJob_PublishesEvent_AfterSaving() {
        when(applicationRepository
                .existsByJobIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(false);
        when(jobServiceClient.getJobById(
                anyLong(), anyString(), anyString()))
                .thenReturn(ApiResponse.success("ok", mockJob));
        when(applicationRepository.save(any(Application.class)))
                .thenReturn(mockApplication);
        doNothing().when(rabbitTemplate).convertAndSend(
                anyString(), anyString(), any(Object.class));

        applicationService.applyForJobWithResume(
                mockRequest, null, "diya@gmail.com");

        verify(rabbitTemplate, times(1))
                .convertAndSend(anyString(),
                        anyString(), any(Object.class));
    }

    // ─── getMyApplications tests ─────────────────────────────────────

    @Test
    void getMyApplications_ReturnsPaginatedResults() {
        Page<Application> mockPage =
                new PageImpl<>(List.of(mockApplication));
        when(applicationRepository.findByApplicantEmail(
                anyString(), any(Pageable.class)))
                .thenReturn(mockPage);

        Page<ApplicationResponse> result =
                applicationService.getMyApplications(
                        "diya@gmail.com", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals("diya@gmail.com",
                result.getContent().get(0).getApplicantEmail());
    }

    @Test
    void getMyApplications_ReturnsEmpty_WhenNoApplications() {
        Page<Application> emptyPage =
                new PageImpl<>(List.of());
        when(applicationRepository.findByApplicantEmail(
                anyString(), any(Pageable.class)))
                .thenReturn(emptyPage);

        Page<ApplicationResponse> result =
                applicationService.getMyApplications(
                        "noone@gmail.com", 0, 10);

        assertNotNull(result);
        assertEquals(0, result.getTotalElements());
    }

    // ─── getApplicationsByJob tests ──────────────────────────────────

    @Test
    void getApplicationsByJob_Success_WhenAdmin() {
        Page<Application> mockPage =
                new PageImpl<>(List.of(mockApplication));
        when(applicationRepository.findByJobId(
                anyLong(), any(Pageable.class)))
                .thenReturn(mockPage);

        Page<ApplicationResponse> result =
                applicationService.getApplicationsByJob(
                        1L, "ADMIN", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void getApplicationsByJob_ThrowsException_WhenNotAdmin() {
        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.getApplicationsByJob(
                        1L, "JOB_SEEKER", 0, 10));

        verify(applicationRepository, never())
                .findByJobId(anyLong(), any(Pageable.class));
    }

    // ─── getApplicationById tests ────────────────────────────────────

    @Test
    void getApplicationById_Success_WhenAdminRequests() {
        when(applicationRepository.findById(1L))
                .thenReturn(Optional.of(mockApplication));

        ApplicationResponse result =
                applicationService.getApplicationById(
                        1L, "admin@zaphire.com", "ADMIN");

        assertNotNull(result);
        assertEquals(1L, result.getId());
    }

    @Test
    void getApplicationById_Success_WhenOwnerRequests() {
        when(applicationRepository.findById(1L))
                .thenReturn(Optional.of(mockApplication));

        ApplicationResponse result =
                applicationService.getApplicationById(
                        1L, "diya@gmail.com", "JOB_SEEKER");

        assertNotNull(result);
        assertEquals("diya@gmail.com",
                result.getApplicantEmail());
    }

    @Test
    void getApplicationById_ThrowsException_WhenNotOwner() {
        when(applicationRepository.findById(1L))
                .thenReturn(Optional.of(mockApplication));

        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.getApplicationById(
                        1L, "other@gmail.com", "JOB_SEEKER"));
    }

    @Test
    void getApplicationById_ThrowsException_WhenNotFound() {
        when(applicationRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(ApplicationNotFoundException.class, () ->
                applicationService.getApplicationById(
                        99L, "admin@zaphire.com", "ADMIN"));
    }

    // ─── updateApplicationStatus tests ──────────────────────────────

    @Test
    void updateStatus_Success_WhenAdmin() {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(ApplicationStatus.SHORTLISTED);
        request.setAdminRemarks("Great profile");

        when(applicationRepository.findById(1L))
                .thenReturn(Optional.of(mockApplication));
        when(applicationRepository.save(any(Application.class)))
                .thenReturn(mockApplication);
        doNothing().when(rabbitTemplate).convertAndSend(
                anyString(), anyString(), any(Object.class));

        ApplicationResponse result =
                applicationService.updateApplicationStatus(
                        1L, request, "ADMIN");

        assertNotNull(result);
        verify(applicationRepository, times(1))
                .save(any(Application.class));
        verify(rabbitTemplate, times(1))
                .convertAndSend(anyString(),
                        anyString(), any(Object.class));
    }

    @Test
    void updateStatus_ThrowsException_WhenNotAdmin() {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(ApplicationStatus.SHORTLISTED);

        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.updateApplicationStatus(
                        1L, request, "JOB_SEEKER"));

        verify(applicationRepository, never())
                .save(any(Application.class));
    }

    @Test
    void updateStatus_ThrowsException_WhenNotFound() {
        UpdateStatusRequest request = new UpdateStatusRequest();
        request.setStatus(ApplicationStatus.SHORTLISTED);

        when(applicationRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(ApplicationNotFoundException.class, () ->
                applicationService.updateApplicationStatus(
                        99L, request, "ADMIN"));
    }

    // ─── withdrawApplication tests ───────────────────────────────────

    @Test
    void withdraw_Success_WhenAppliedStatus() {
        when(applicationRepository
                .findByIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(Optional.of(mockApplication));
        doNothing().when(applicationRepository)
                .delete(any(Application.class));

        ApiResponse<Void> result =
                applicationService.withdrawApplication(
                        1L, "diya@gmail.com");

        assertTrue(result.isSuccess());
        verify(applicationRepository, times(1))
                .delete(any(Application.class));
    }

    @Test
    void withdraw_ThrowsException_WhenNotAppliedStatus() {
        mockApplication.setStatus(ApplicationStatus.SHORTLISTED);
        when(applicationRepository
                .findByIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(Optional.of(mockApplication));

        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.withdrawApplication(
                        1L, "diya@gmail.com"));

        verify(applicationRepository, never())
                .delete(any(Application.class));
    }

    @Test
    void withdraw_ThrowsException_WhenNotFound() {
        when(applicationRepository
                .findByIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(Optional.empty());

        assertThrows(ApplicationNotFoundException.class, () ->
                applicationService.withdrawApplication(
                        1L, "diya@gmail.com"));
    }

    @Test
    void withdraw_ThrowsException_WhenHiredStatus() {
        mockApplication.setStatus(ApplicationStatus.HIRED);
        when(applicationRepository
                .findByIdAndApplicantEmail(
                        anyLong(), anyString()))
                .thenReturn(Optional.of(mockApplication));

        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.withdrawApplication(
                        1L, "diya@gmail.com"));
    }

    // ─── cascade delete tests ────────────────────────────────────────

    @Test
    void deleteByUser_DeletesAllApplications() {
        doNothing().when(applicationRepository)
                .deleteAllByApplicantEmail(anyString());

        applicationService.deleteApplicationsByUser(
                "diya@gmail.com");

        verify(applicationRepository, times(1))
                .deleteAllByApplicantEmail("diya@gmail.com");
    }

    @Test
    void deleteByJob_DeletesAllApplications() {
        doNothing().when(applicationRepository)
                .deleteAllByJobId(anyLong());

        applicationService.deleteApplicationsByJob(1L);

        verify(applicationRepository, times(1))
                .deleteAllByJobId(1L);
    }

    // ─── countApplicationsByJob tests ────────────────────────────────

    @Test
    void countApplicationsByJob_ReturnsCorrectCount() {
        when(applicationRepository.countByJobId(1L))
                .thenReturn(5L);

        long count = applicationService.countApplicationsByJob(1L);

        assertEquals(5L, count);
        verify(applicationRepository, times(1))
                .countByJobId(1L);
    }

    // ─── getApplicationsByStatus tests ───────────────────────────────

    @Test
    void getApplicationsByStatus_Success_WhenAdmin() {
        Page<Application> mockPage =
                new PageImpl<>(List.of(mockApplication));
        when(applicationRepository.findByJobIdAndStatus(
                anyLong(), any(ApplicationStatus.class),
                any(Pageable.class)))
                .thenReturn(mockPage);

        Page<ApplicationResponse> result =
                applicationService.getApplicationsByStatus(
                        1L, ApplicationStatus.APPLIED,
                        "ADMIN", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void getApplicationsByStatus_ThrowsException_WhenNotAdmin() {
        assertThrows(UnauthorizedActionException.class, () ->
                applicationService.getApplicationsByStatus(
                        1L, ApplicationStatus.APPLIED,
                        "JOB_SEEKER", 0, 10));
    }
}