package com.zaphire2.jobservice.service.impl;

import com.zaphire2.jobservice.dto.ApiResponse;
import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.entity.JobPosting;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.event.JobDeletedEvent;
import com.zaphire2.jobservice.exception.JobNotFoundException;
import com.zaphire2.jobservice.exception.UnauthorizedActionException;
import com.zaphire2.jobservice.repository.JobPostingRepository;
import com.zaphire2.jobservice.service.JobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import com.zaphire2.jobservice.config.RabbitMQConfig;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class JobServiceImpl implements JobService {

    private final JobPostingRepository jobPostingRepository;
    private final RabbitTemplate rabbitTemplate;

    @Override
    @Transactional
    public JobPostingResponse createJob(JobPostingRequest request,
                                        String postedBy, String role) {
        log.info("Admin {} creating job: {}", postedBy, request.getTitle());

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException("Only admins can post jobs");
        }

        JobPosting job = JobPosting.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .location(request.getLocation())
                .department(request.getDepartment())
                .requiredSkills(request.getRequiredSkills())
                .experienceRequired(request.getExperienceRequired())
                .postedBy(postedBy)
                .build();

        JobPosting saved = jobPostingRepository.save(job);
        log.info("Job created with ID: {}", saved.getId());
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> getAllOpenJobs(int page, int size, String sortBy) {
        log.info("Fetching open jobs - page:{}, size:{}", page, size);
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).descending());
        return jobPostingRepository.findByStatus(JobStatus.OPEN, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> searchJobs(String keyword, int page, int size) {
        log.info("Searching jobs with keyword: {}", keyword);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("createdAt").descending());
        return jobPostingRepository
                .searchByKeyword(JobStatus.OPEN, keyword, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public JobPostingResponse getJobById(Long id) {
        log.info("Fetching job ID: {}", id);
        return jobPostingRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() ->
                        new JobNotFoundException("Job not found with ID: " + id));
    }

    @Override
    @Transactional
    public JobPostingResponse updateJob(Long id, JobPostingRequest request,
                                        String updatedBy, String role) {
        log.info("Admin {} updating job ID: {}", updatedBy, id);

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException("Only admins can update jobs");
        }

        JobPosting job = jobPostingRepository.findById(id)
                .orElseThrow(() ->
                        new JobNotFoundException("Job not found with ID: " + id));

        if (job.getStatus() == JobStatus.CLOSED) {
            throw new UnauthorizedActionException("Cannot update a closed job");
        }

        job.setTitle(request.getTitle());
        job.setDescription(request.getDescription());
        job.setLocation(request.getLocation());
        job.setDepartment(request.getDepartment());
        job.setRequiredSkills(request.getRequiredSkills());
        job.setExperienceRequired(request.getExperienceRequired());

        JobPosting updated = jobPostingRepository.save(job);
        log.info("Job updated: {}", id);
        return toResponse(updated);
    }

    @Override
    @Transactional
    public ApiResponse<Void> closeJob(Long id, String closedBy, String role) {
        log.info("Admin {} closing job ID: {}", closedBy, id);

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException("Only admins can close jobs");
        }

        JobPosting job = jobPostingRepository.findById(id)
                .orElseThrow(() ->
                        new JobNotFoundException("Job not found with ID: " + id));

        if (job.getStatus() == JobStatus.CLOSED) {
            throw new UnauthorizedActionException("Job is already closed");
        }

        job.setStatus(JobStatus.CLOSED);
        job.setClosedAt(LocalDateTime.now());
        jobPostingRepository.save(job);

        log.info("Job closed: {}", id);
        return ApiResponse.success("Job closed successfully", null);
    }

    @Override
    @Transactional
    public ApiResponse<Void> deleteJob(Long id,
                                       String email,
                                       String role) {

        log.info("Admin deleting job ID: {}", id);

        if (!"ADMIN".equals(role)) {
            throw new UnauthorizedActionException(
                    "Only admins can delete jobs");
        }

        JobPosting job = jobPostingRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(
                        "Job not found with ID: " + id));

        jobPostingRepository.delete(job);

        log.info("Job deleted from DB: {}", id);

        try {
            JobDeletedEvent event = new JobDeletedEvent(id);

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.JOB_DELETED_ROUTING_KEY,
                    event
            );

            log.info("JobDeletedEvent published for job: {}", id);

        } catch (Exception e) {
            log.error(
                    "Failed to publish JobDeletedEvent for job {}",
                    id,
                    e
            );
        }

        return ApiResponse.success(
                "Job deleted successfully",
                null
        );
    }


    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> getMyPostedJobs(String postedBy,
                                                    int page, int size) {
        log.info("Fetching jobs by admin: {}", postedBy);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("createdAt").descending());
        return jobPostingRepository.findByPostedBy(postedBy, pageable)
                .map(this::toResponse);
    }
    
    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> searchByLocation(String location,
                                                     int page, int size) {
        log.info("Searching jobs in location: {}", location);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("createdAt").descending());
        return jobPostingRepository
                .findByStatusAndLocationContainingIgnoreCase(
                        JobStatus.OPEN, location, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> searchByLocationAndKeyword(
            String location, String keyword, int page, int size) {
        log.info("Searching jobs - location: {}, keyword: {}",
                location, keyword);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("createdAt").descending());
        return jobPostingRepository
                .searchByLocationAndKeyword(
                        JobStatus.OPEN, location, keyword, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<JobPostingResponse> searchByDepartment(String department,
                                                       int page, int size) {
        log.info("Searching jobs in department: {}", department);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("createdAt").descending());
        return jobPostingRepository
                .findByStatusAndDepartmentContainingIgnoreCase(
                        JobStatus.OPEN, department, pageable)
                .map(this::toResponse);
    }

    private JobPostingResponse toResponse(JobPosting job) {
        return JobPostingResponse.builder()
                .id(job.getId())
                .title(job.getTitle())
                .description(job.getDescription())
                .location(job.getLocation())
                .department(job.getDepartment())
                .requiredSkills(job.getRequiredSkills())
                .experienceRequired(job.getExperienceRequired())
                .status(job.getStatus())
                .postedBy(job.getPostedBy())
                .createdAt(job.getCreatedAt())
                .closedAt(job.getClosedAt())
                .build();
    }
}
