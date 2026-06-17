package com.zaphire2.jobservice.service.impl;

import com.zaphire2.jobservice.dto.ApiResponse;
import com.zaphire2.jobservice.dto.JobPostingRequest;
import com.zaphire2.jobservice.dto.JobPostingResponse;
import com.zaphire2.jobservice.entity.JobPosting;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.WorkMode;
import com.zaphire2.jobservice.event.JobClosedEvent;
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
import org.springframework.util.StringUtils;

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
        log.info("User {} creating job: {}", postedBy, request.getTitle());

        if (!canCreateJobs(role)) {
            throw new UnauthorizedActionException(
                    "Only recruiters and admins can post jobs");
        }

        JobPosting job = JobPosting.builder()
                .title(request.getTitle())
                .summary(request.getSummary())
                .description(request.getDescription())
                .companyName(request.getCompanyName())
                .location(request.getLocation())
                .department(request.getDepartment())
                .requiredSkills(request.getRequiredSkills())
                .preferredSkills(request.getPreferredSkills())
                .experienceRequired(request.getExperienceRequired())
                .employmentType(request.getEmploymentType())
                .workMode(request.getWorkMode())
                .minSalary(request.getMinSalary())
                .maxSalary(request.getMaxSalary())
                .openings(request.getOpenings())
                .applicationDeadline(request.getApplicationDeadline())
                .benefits(request.getBenefits())
                .interviewProcess(request.getInterviewProcess())
                .status(request.getStatus())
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
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(resolveSortBy(sortBy)).descending());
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
        log.info("User {} updating job ID: {}", updatedBy, id);

        JobPosting job = jobPostingRepository.findById(id)
                .orElseThrow(() ->
                        new JobNotFoundException("Job not found with ID: " + id));

        validateOwner(job, updatedBy, role);

        if (job.getStatus() == JobStatus.CLOSED) {
            throw new UnauthorizedActionException("Cannot update a closed job");
        }

        job.setTitle(request.getTitle());
        job.setSummary(request.getSummary());
        job.setDescription(request.getDescription());
        job.setCompanyName(request.getCompanyName());
        job.setLocation(request.getLocation());
        job.setDepartment(request.getDepartment());
        job.setRequiredSkills(request.getRequiredSkills());
        job.setPreferredSkills(request.getPreferredSkills());
        job.setExperienceRequired(request.getExperienceRequired());
        job.setEmploymentType(request.getEmploymentType());
        job.setWorkMode(request.getWorkMode());
        job.setMinSalary(request.getMinSalary());
        job.setMaxSalary(request.getMaxSalary());
        job.setOpenings(request.getOpenings());
        job.setApplicationDeadline(request.getApplicationDeadline());
        job.setBenefits(request.getBenefits());
        job.setInterviewProcess(request.getInterviewProcess());
        if (request.getStatus() != null) {
            job.setStatus(request.getStatus());
        }

        JobPosting updated = jobPostingRepository.save(job);
        log.info("Job updated: {}", id);
        return toResponse(updated);
    }

    @Override
    @Transactional
    public ApiResponse<Void> closeJob(Long id, String closedBy, String role) {
        log.info("User {} closing job ID: {}", closedBy, id);

        JobPosting job = jobPostingRepository.findById(id)
                .orElseThrow(() ->
                        new JobNotFoundException("Job not found with ID: " + id));

        validateOwner(job, closedBy, role);

        if (job.getStatus() == JobStatus.CLOSED) {
            throw new UnauthorizedActionException("Job is already closed");
        }

        job.setStatus(JobStatus.CLOSED);
        job.setClosedAt(LocalDateTime.now());
        jobPostingRepository.save(job);
        publishJobClosedEvent(job);

        log.info("Job closed: {}", id);
        return ApiResponse.success("Job closed successfully", null);
    }

    @Override
    @Transactional
    public ApiResponse<Void> deleteJob(Long id,
                                       String email,
                                       String role) {

        log.info("User {} deleting job ID: {}", email, id);

        JobPosting job = jobPostingRepository.findById(id)
                .orElseThrow(() -> new JobNotFoundException(
                        "Job not found with ID: " + id));

        validateOwner(job, email, role);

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
                                                    String role,
                                                    int page, int size) {
        log.info("Fetching jobs by recruiter/admin: {}", postedBy);
        if (!canCreateJobs(role)) {
            throw new UnauthorizedActionException(
                    "Only recruiters and admins can view posted jobs");
        }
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
    public Page<JobPostingResponse> filterJobs(String location,
                                               String keyword,
                                               String department,
                                               EmploymentType employmentType,
                                               WorkMode workMode,
                                               int page,
                                               int size) {
        log.info("Filtering jobs - location: {}, keyword: {}, department: {}, employmentType: {}, workMode: {}",
                location, keyword, department, employmentType, workMode);
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("createdAt").descending());
        return jobPostingRepository
                .filterJobs(
                        JobStatus.OPEN,
                        normalize(location),
                        normalize(keyword),
                        normalize(department),
                        employmentType,
                        workMode,
                        pageable)
                .map(this::toResponse);
    }

    private JobPostingResponse toResponse(JobPosting job) {
        return JobPostingResponse.builder()
                .id(job.getId())
                .title(job.getTitle())
                .summary(job.getSummary())
                .description(job.getDescription())
                .companyName(job.getCompanyName())
                .location(job.getLocation())
                .department(job.getDepartment())
                .requiredSkills(job.getRequiredSkills())
                .preferredSkills(job.getPreferredSkills())
                .experienceRequired(job.getExperienceRequired())
                .employmentType(job.getEmploymentType())
                .workMode(job.getWorkMode())
                .minSalary(job.getMinSalary())
                .maxSalary(job.getMaxSalary())
                .openings(job.getOpenings())
                .applicationDeadline(job.getApplicationDeadline())
                .benefits(job.getBenefits())
                .interviewProcess(job.getInterviewProcess())
                .status(job.getStatus())
                .postedBy(job.getPostedBy())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .closedAt(job.getClosedAt())
                .build();
    }

    private boolean canCreateJobs(String role) {
        return "ADMIN".equals(role) || "RECRUITER".equals(role);
    }

    private void validateOwner(JobPosting job,
                               String actorEmail,
                               String role) {
        if ("ADMIN".equals(role)) {
            return;
        }
        if (!"RECRUITER".equals(role)
                || !job.getPostedBy().equalsIgnoreCase(actorEmail)) {
            throw new UnauthorizedActionException(
                    "You do not have access to manage this job");
        }
    }

    private void publishJobClosedEvent(JobPosting job) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.JOB_CLOSED_ROUTING_KEY,
                    new JobClosedEvent(
                            job.getId(),
                            job.getTitle(),
                            job.getCompanyName())
            );
            log.info("JobClosedEvent published for job: {}",
                    job.getId());
        } catch (Exception e) {
            log.error("Failed to publish JobClosedEvent for job {}",
                    job.getId(), e);
        }
    }

    private String resolveSortBy(String sortBy) {
        if (!StringUtils.hasText(sortBy)) {
            return "createdAt";
        }
        return switch (sortBy) {
            case "applicationDeadline", "minSalary", "maxSalary",
                    "createdAt", "updatedAt" -> sortBy;
            default -> "createdAt";
        };
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value : null;
    }
}
