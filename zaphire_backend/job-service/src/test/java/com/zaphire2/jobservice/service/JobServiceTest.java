package com.zaphire2.jobservice.service;

import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.entity.JobPosting;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.WorkMode;
import com.zaphire2.jobservice.exception.UnauthorizedActionException;
import com.zaphire2.jobservice.repository.JobPostingRepository;
import com.zaphire2.jobservice.service.impl.JobServiceImpl;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobPostingRepository jobPostingRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private JobServiceImpl jobService;

    private JobPosting mockJob;
    private JobPostingRequest mockRequest;

    @BeforeEach
    void setUp() {
        mockJob = new JobPosting();
        mockJob.setId(1L);
        mockJob.setTitle("Java Developer");
        mockJob.setSummary("Build hiring workflows");
        mockJob.setDescription("Spring Boot experience required");
        mockJob.setCompanyName("ZapHire");
        mockJob.setLocation("Hyderabad");
        mockJob.setDepartment("Engineering");
        mockJob.setRequiredSkills("Java, Spring Boot");
        mockJob.setPreferredSkills("Docker, AWS");
        mockJob.setExperienceRequired(2);
        mockJob.setEmploymentType(EmploymentType.FULL_TIME);
        mockJob.setWorkMode(WorkMode.HYBRID);
        mockJob.setStatus(JobStatus.OPEN);
        mockJob.setPostedBy("recruiter@company.com");
        mockJob.setCreatedAt(LocalDateTime.now());

        mockRequest = new JobPostingRequest();
        mockRequest.setTitle("Java Developer");
        mockRequest.setSummary("Build hiring workflows");
        mockRequest.setDescription("Spring Boot experience required");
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
    void createJob_AllowsRecruiters() {
        when(jobPostingRepository.save(any(JobPosting.class)))
                .thenAnswer(invocation -> {
                    JobPosting job = invocation.getArgument(0);
                    job.setId(1L);
                    return job;
                });

        JobPostingResponse response = jobService.createJob(
                mockRequest, "recruiter@company.com", "RECRUITER");

        assertEquals("Java Developer", response.getTitle());
        assertEquals("ZapHire", response.getCompanyName());
        assertEquals(JobStatus.OPEN, response.getStatus());
    }

    @Test
    void createJob_RejectsJobSeekers() {
        assertThrows(UnauthorizedActionException.class, () ->
                jobService.createJob(
                        mockRequest, "diya@gmail.com", "JOB_SEEKER"));
    }

    @Test
    void updateJob_AllowsOwningRecruiter() {
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));
        when(jobPostingRepository.save(any(JobPosting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        JobPostingResponse response = jobService.updateJob(
                1L, mockRequest, "recruiter@company.com", "RECRUITER");

        assertEquals("Java Developer", response.getTitle());
        assertEquals("recruiter@company.com", response.getPostedBy());
    }

    @Test
    void closeJob_UpdatesStatusAndPublishesEvent() {
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));
        when(jobPostingRepository.save(any(JobPosting.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = jobService.closeJob(
                1L, "recruiter@company.com", "RECRUITER");

        assertTrue(response.isSuccess());
        assertEquals(JobStatus.CLOSED, mockJob.getStatus());
        verify(rabbitTemplate, times(1))
                .convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void getMyPostedJobs_ReturnsRecruiterJobs() {
        when(jobPostingRepository.findByPostedBy(
                eq("recruiter@company.com"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(mockJob)));

        Page<JobPostingResponse> result = jobService.getMyPostedJobs(
                "recruiter@company.com", "RECRUITER", 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("Java Developer", result.getContent().get(0).getTitle());
    }
}
