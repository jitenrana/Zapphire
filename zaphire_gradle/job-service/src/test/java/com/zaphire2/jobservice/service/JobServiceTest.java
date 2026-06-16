package com.zaphire2.jobservice.service;

import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.entity.JobPosting;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.exception.JobNotFoundException;
import com.zaphire2.jobservice.exception.UnauthorizedActionException;
import com.zaphire2.jobservice.repository.JobPostingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobPostingRepository jobPostingRepository;

    @InjectMocks
    private JobService jobService;

    private JobPosting mockJob;
    private JobPostingRequest mockRequest;

    @BeforeEach
    void setUp() {
        mockJob = new JobPosting();
        mockJob.setId(1L);
        mockJob.setTitle("Java Developer");
        mockJob.setDescription("Spring Boot experience required");
        mockJob.setLocation("Hyderabad");
        mockJob.setDepartment("Engineering");
        mockJob.setRequiredSkills("Java, Spring Boot");
        mockJob.setExperienceRequired(2);
        mockJob.setStatus(JobStatus.OPEN);
        mockJob.setPostedBy("admin@zaphire.com");
        mockJob.setCreatedAt(LocalDateTime.now());

        mockRequest = new JobPostingRequest();
        mockRequest.setTitle("Java Developer");
        mockRequest.setDescription("Spring Boot experience required");
        mockRequest.setLocation("Hyderabad");
        mockRequest.setDepartment("Engineering");
        mockRequest.setRequiredSkills("Java, Spring Boot");
        mockRequest.setExperienceRequired(2);
    }

    @Test
    void createJob_Success_WhenAdminRole() {
        when(jobPostingRepository.save(any(JobPosting.class))).thenReturn(mockJob);

        JobPostingResponse response = jobService.createJob(
                mockRequest, "admin@zaphire.com", "ADMIN");

        assertNotNull(response);
        assertEquals("Java Developer", response.getTitle());
        verify(jobPostingRepository, times(1)).save(any(JobPosting.class));
    }

    @Test
    void createJob_ThrowsException_WhenNotAdmin() {
        assertThrows(UnauthorizedActionException.class, () ->
                jobService.createJob(mockRequest, "user@test.com", "JOB_SEEKER"));

        verify(jobPostingRepository, never()).save(any());
    }

    @Test
    void getJobById_Success_WhenJobExists() {
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));

        JobPostingResponse response = jobService.getJobById(1L);

        assertNotNull(response);
        assertEquals(1L, response.getId());
        assertEquals("Java Developer", response.getTitle());
    }

    @Test
    void getJobById_ThrowsException_WhenJobNotFound() {
        when(jobPostingRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(JobNotFoundException.class, () ->
                jobService.getJobById(99L));
    }

    @Test
    void getAllOpenJobs_ReturnsPaginatedResults() {
        Page<JobPosting> mockPage = new PageImpl<>(List.of(mockJob));
        when(jobPostingRepository.findByStatus(eq(JobStatus.OPEN), any(Pageable.class)))
                .thenReturn(mockPage);

        Page<JobPostingResponse> result = jobService.getAllOpenJobs(0, 10, "createdAt");

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void updateJob_Success_WhenAdminAndJobOpen() {
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));
        when(jobPostingRepository.save(any(JobPosting.class))).thenReturn(mockJob);

        JobPostingResponse response = jobService.updateJob(
                1L, mockRequest, "admin@zaphire.com", "ADMIN");

        assertNotNull(response);
        verify(jobPostingRepository, times(1)).save(any(JobPosting.class));
    }

    @Test
    void updateJob_ThrowsException_WhenJobIsClosed() {
        mockJob.setStatus(JobStatus.CLOSED);
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));

        assertThrows(UnauthorizedActionException.class, () ->
                jobService.updateJob(1L, mockRequest, "admin@zaphire.com", "ADMIN"));
    }

    @Test
    void closeJob_Success_WhenAdminAndJobOpen() {
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));
        when(jobPostingRepository.save(any(JobPosting.class))).thenReturn(mockJob);

        var response = jobService.closeJob(1L, "admin@zaphire.com", "ADMIN");

        assertTrue(response.isSuccess());
        verify(jobPostingRepository, times(1)).save(any(JobPosting.class));
    }

    @Test
    void closeJob_ThrowsException_WhenAlreadyClosed() {
        mockJob.setStatus(JobStatus.CLOSED);
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));

        assertThrows(UnauthorizedActionException.class, () ->
                jobService.closeJob(1L, "admin@zaphire.com", "ADMIN"));
    }

    @Test
    void deleteJob_Success_WhenAdmin() {
        when(jobPostingRepository.findById(1L)).thenReturn(Optional.of(mockJob));
        doNothing().when(jobPostingRepository).delete(any(JobPosting.class));

        var response = jobService.deleteJob(1L, "admin@zaphire.com", "ADMIN");

        assertTrue(response.isSuccess());
        verify(jobPostingRepository, times(1)).delete(any(JobPosting.class));
    }

    @Test
    void deleteJob_ThrowsException_WhenNotAdmin() {
        assertThrows(UnauthorizedActionException.class, () ->
                jobService.deleteJob(1L, "user@test.com", "JOB_SEEKER"));

        verify(jobPostingRepository, never()).delete(any());
    }

    @Test
    void searchJobs_ReturnsPaginatedResults() {
        Page<JobPosting> mockPage = new PageImpl<>(List.of(mockJob));
        when(jobPostingRepository.searchByKeyword(
                eq(JobStatus.OPEN), eq("Java"), any(Pageable.class)))
                .thenReturn(mockPage);

        Page<JobPostingResponse> result = jobService.searchJobs("Java", 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
    }
}