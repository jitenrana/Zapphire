package com.zaphire2.screeningservice.service.impl;

import com.zaphire2.screeningservice.client.ApplicationServiceClient;
import com.zaphire2.screeningservice.client.JobServiceClient;
import com.zaphire2.screeningservice.dto.*;
import com.zaphire2.screeningservice.entity.ScreeningResult;
import com.zaphire2.screeningservice.exception.ResourceNotFoundException;
import com.zaphire2.screeningservice.exception.ScreeningException;
import com.zaphire2.screeningservice.repository.ScreeningResultRepository;
import com.zaphire2.screeningservice.service.ResumeScreeningService;
import com.zaphire2.screeningservice.service.ResumeTextExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;

import java.io.InputStream;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeScreeningServiceImpl implements ResumeScreeningService {

    private final ScreeningResultRepository screeningResultRepository;
    private final ResumeTextExtractor textExtractor;
    private final S3Client s3Client;
    private final ApplicationServiceClient applicationServiceClient;
    private final JobServiceClient jobServiceClient;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    private static final List<String> TECH_KEYWORDS = Arrays.asList(
            "microservices", "rest api", "spring boot", "spring",
            "hibernate", "jpa", "docker", "kubernetes", "aws", "git",
            "agile", "scrum", "ci/cd", "jenkins", "maven", "gradle",
            "junit", "testing", "sql", "nosql", "mongodb", "redis",
            "kafka", "rabbitmq", "oauth", "jwt", "security",
            "design patterns", "solid", "clean code", "tdd",
            "distributed systems", "cloud", "devops", "linux",
            "python", "java", "javascript"
    );

    @Override
    @Transactional
    public ScreeningResultResponse screenResume(Long applicationId,
                                                String adminEmail) {
        log.info("Starting screening for application ID: {}",
                applicationId);

        if (screeningResultRepository
                .existsByApplicationId(applicationId)) {
            log.info("Application {} already screened, " +
                    "returning existing result", applicationId);
            return toResponse(screeningResultRepository
                    .findByApplicationId(applicationId).get());
        }

        log.info("Fetching application details for ID: {}",
                applicationId);
        ApiResponse<ApplicationResponse> appResponse =
                applicationServiceClient.getApplicationById(
                        applicationId, adminEmail, "ADMIN");

        ApplicationResponse application = appResponse.getData();
        if (application == null) {
            log.error("Application not found: {}", applicationId);
            throw new ResourceNotFoundException(
                    "Application not found: " + applicationId);
        }

        if (application.getResumeUrl() == null
                || application.getResumeUrl().isEmpty()) {
            log.error("No resume for application: {}", applicationId);
            throw new ScreeningException(
                    "No resume uploaded for this application");
        }

        log.info("Fetching job details for ID: {}",
                application.getJobId());
        ApiResponse<JobResponse> jobResponse =
                jobServiceClient.getJobById(
                        application.getJobId(), adminEmail, "ADMIN");

        JobResponse job = jobResponse.getData();
        if (job == null) {
            log.error("Job not found: {}", application.getJobId());
            throw new ResourceNotFoundException(
                    "Job not found: " + application.getJobId());
        }

        log.info("Downloading resume from S3: {}",
                application.getResumeUrl());
        String resumeText = downloadAndExtractText(
                application.getResumeUrl());

        if (resumeText.isEmpty()) {
            log.error("Text extraction failed for application: {}",
                    applicationId);
            throw new ScreeningException(
                    "Could not extract text from resume");
        }

        log.info("Running scoring engine for application: {}",
                applicationId);
        ScreeningScore score = calculateScore(
                resumeText,
                job.getRequiredSkills(),
                job.getExperienceRequired(),
                application.getTotalExperience());

        ScreeningResult.ScreeningStatus status =
                determineStatus(score.totalScore);

        ScreeningResult result = ScreeningResult.builder()
                .applicationId(applicationId)
                .jobId(application.getJobId())
                .applicantEmail(application.getApplicantEmail())
                .applicantName(application.getApplicantName())
                .resumeUrl(application.getResumeUrl())
                .resumeFileName(application.getResumeFileName() != null
                        ? application.getResumeFileName() : "resume")
                .skillsScore(score.skillsScore)
                .experienceScore(score.experienceScore)
                .keywordsScore(score.keywordsScore)
                .totalScore(score.totalScore)
                .matchedSkills(score.matchedSkills)
                .matchedKeywords(score.matchedKeywords)
                .extractedExperience(score.extractedExperience)
                .jobRequiredSkills(job.getRequiredSkills())
                .jobRequiredExperience(job.getExperienceRequired())
                .screeningStatus(status)
                .build();

        ScreeningResult saved = screeningResultRepository.save(result);
        log.info("Screening saved — application: {}, score: {}, " +
                        "status: {}", applicationId,
                score.totalScore, status);

        return toResponse(saved);
    }

    @Override
    @Transactional
    public Page<ScreeningResultResponse> screenAllForJob(
            Long jobId,
            List<Long> applicationIds,
            String adminEmail,
            int page, int size) {

        log.info("Screening {} applications for job {}",
                applicationIds.size(), jobId);

        for (Long appId : applicationIds) {
            try {
                log.info("Screening application: {}", appId);
                screenResume(appId, adminEmail);
            } catch (Exception e) {
                log.error("Failed to screen application {}: {}",
                        appId, e.getMessage());
            }
        }

        log.info("Returning ranked results for job: {}", jobId);
        Pageable pageable = PageRequest.of(page, size);
        return screeningResultRepository
                .findByJobIdOrderByTotalScoreDesc(jobId, pageable)
                .map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ScreeningResultResponse> getRankedCandidates(
            Long jobId, int page, int size, String role) {
        log.info("Fetching ranked candidates for job: {} " +
                "page: {} size: {}", jobId, page, size);

        if (!"ADMIN".equals(role)) {
            throw new ScreeningException(
                    "Only admins can view screening results");
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<ScreeningResultResponse> results =
                screeningResultRepository
                        .findByJobIdOrderByTotalScoreDesc(
                                jobId, pageable)
                        .map(this::toResponse);

        log.info("Found {} candidates for job: {}",
                results.getTotalElements(), jobId);
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ScreeningResultResponse> getTopCandidates(
            Long jobId, Double minScore,
            int page, int size, String role) {
        log.info("Fetching top candidates for job: {} " +
                        "minScore: {} page: {} size: {}",
                jobId, minScore, page, size);

        if (!"ADMIN".equals(role)) {
            throw new ScreeningException(
                    "Only admins can view screening results");
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<ScreeningResultResponse> results =
                screeningResultRepository
                        .findTopCandidates(jobId, minScore, pageable)
                        .map(this::toResponse);

        log.info("Found {} top candidates for job: {}",
                results.getTotalElements(), jobId);
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public ScreeningResultResponse getByApplicationId(
            Long applicationId, String role) {
        log.info("Fetching screening result for application: {}",
                applicationId);

        if (!"ADMIN".equals(role)) {
            throw new ScreeningException(
                    "Only admins can view screening results");
        }

        return screeningResultRepository
                .findByApplicationId(applicationId)
                .map(this::toResponse)
                .orElseThrow(() -> {
                    log.error("Screening result not found for: {}",
                            applicationId);
                    return new ResourceNotFoundException(
                            "Screening result not found for " +
                                    "application: " + applicationId);
                });
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ScreeningResultResponse> getByStatus(
            Long jobId,
            ScreeningResult.ScreeningStatus status,
            int page, int size, String role) {
        log.info("Fetching {} candidates for job: {} " +
                "page: {} size: {}", status, jobId, page, size);

        if (!"ADMIN".equals(role)) {
            throw new ScreeningException(
                    "Only admins can view screening results");
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<ScreeningResultResponse> results =
                screeningResultRepository
                        .findByJobIdAndScreeningStatus(
                                jobId, status, pageable)
                        .map(this::toResponse);

        log.info("Found {} {} candidates for job: {}",
                results.getTotalElements(), status, jobId);
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public long countByJobId(Long jobId) {
        long count = screeningResultRepository.countByJobId(jobId);
        log.info("Total screened for job {}: {}", jobId, count);
        return count;
    }

    private String downloadAndExtractText(String resumeUrl) {
        try {
            String s3Key = extractS3Key(resumeUrl);
            log.info("Downloading from S3 key: {}", s3Key);

            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .build();

            InputStream inputStream = s3Client.getObject(getRequest);
            String text = textExtractor.extractText(inputStream);
            log.info("Text extracted, length: {}", text.length());
            return text;

        } catch (Exception e) {
            log.error("S3 download failed: {}", e.getMessage());
            return "";
        }
    }

    private String extractS3Key(String resumeUrl) {
        int idx = resumeUrl.indexOf("amazonaws.com/");
        if (idx == -1) {
            throw new ScreeningException(
                    "Invalid S3 URL: " + resumeUrl);
        }
        return resumeUrl.substring(
                idx + "amazonaws.com/".length());
    }

    private ScreeningScore calculateScore(String resumeText,
                                          String requiredSkills,
                                          int requiredExperience,
                                          Integer candidateExperience) {
        log.info("Calculating score — required skills: {}, " +
                        "required experience: {}",
                requiredSkills, requiredExperience);

        SkillsResult skillsResult =
                calculateSkillsScore(resumeText, requiredSkills);
        ExperienceResult expResult = calculateExperienceScore(
                resumeText, requiredExperience, candidateExperience);
        KeywordsResult keywordsResult =
                calculateKeywordsScore(resumeText);

        double total = skillsResult.score
                + expResult.score
                + keywordsResult.score;
        total = Math.min(total, 100.0);
        total = Math.round(total * 10.0) / 10.0;

        log.info("Final score breakdown — Skills: {}/50, " +
                        "Experience: {}/30, Keywords: {}/20, Total: {}/100",
                skillsResult.score, expResult.score,
                keywordsResult.score, total);

        return new ScreeningScore(
                skillsResult.score,
                expResult.score,
                keywordsResult.score,
                total,
                skillsResult.matchedSkills,
                keywordsResult.matchedKeywords,
                expResult.extractedExperience);
    }

    private SkillsResult calculateSkillsScore(String resumeText,
                                              String requiredSkills) {
        if (requiredSkills == null || requiredSkills.isEmpty()) {
            log.warn("No required skills defined for job");
            return new SkillsResult(0, "");
        }

        String[] skills = requiredSkills.toLowerCase().split("[,;]");
        int total = skills.length;
        int matched = 0;
        List<String> matchedList = new ArrayList<>();

        for (String skill : skills) {
            String trimmed = skill.trim();
            if (!trimmed.isEmpty()
                    && resumeText.contains(trimmed)) {
                matched++;
                matchedList.add(trimmed);
            }
        }

        double score = total > 0
                ? Math.round(((double) matched / total)
                * 50.0 * 10.0) / 10.0
                : 0;

        log.info("Skills scoring: {}/{} matched → {}/50",
                matched, total, score);

        return new SkillsResult(score,
                String.join(", ", matchedList));
    }

    private ExperienceResult calculateExperienceScore(
            String resumeText,
            int requiredExperience,
            Integer candidateExperience) {

        int experience = candidateExperience != null
                ? candidateExperience
                : extractExperienceFromText(resumeText);

        double score;
        if (requiredExperience == 0) {
            score = 30.0;
        } else if (experience >= requiredExperience) {
            score = 30.0;
        } else if (experience > 0) {
            score = Math.round(
                    ((double) experience / requiredExperience)
                            * 30.0 * 10.0) / 10.0;
        } else {
            score = 0;
        }

        log.info("Experience scoring: required={}, candidate={} " +
                "→ {}/30", requiredExperience, experience, score);

        return new ExperienceResult(score, experience);
    }

    private int extractExperienceFromText(String resumeText) {
        try {
            java.util.regex.Pattern pattern =
                    java.util.regex.Pattern.compile(
                            "(\\d+)\\s*\\+?\\s*(years?|yrs?)" +
                                    "\\s*(of)?\\s*(experience|exp)?",
                            java.util.regex.Pattern.CASE_INSENSITIVE);
            java.util.regex.Matcher matcher =
                    pattern.matcher(resumeText);
            int maxYears = 0;
            while (matcher.find()) {
                int years = Integer.parseInt(matcher.group(1));
                if (years < 50) {
                    maxYears = Math.max(maxYears, years);
                }
            }
            log.info("Extracted experience from text: {} years",
                    maxYears);
            return maxYears;
        } catch (Exception e) {
            log.warn("Experience extraction failed: {}",
                    e.getMessage());
            return 0;
        }
    }

    private KeywordsResult calculateKeywordsScore(String resumeText) {
        int matched = 0;
        List<String> matchedList = new ArrayList<>();

        for (String keyword : TECH_KEYWORDS) {
            if (resumeText.contains(keyword.toLowerCase())) {
                matched++;
                matchedList.add(keyword);
            }
        }

        double score = Math.min(
                Math.round(((double) matched / 10.0)
                        * 20.0 * 10.0) / 10.0,
                20.0);

        log.info("Keywords scoring: {}/{} matched → {}/20",
                matched, TECH_KEYWORDS.size(), score);

        return new KeywordsResult(score,
                String.join(", ", matchedList));
    }

    private ScreeningResult.ScreeningStatus determineStatus(
            double score) {
        if (score >= 80) return ScreeningResult.ScreeningStatus.EXCELLENT;
        if (score >= 60) return ScreeningResult.ScreeningStatus.GOOD;
        if (score >= 40) return ScreeningResult.ScreeningStatus.AVERAGE;
        return ScreeningResult.ScreeningStatus.POOR;
    }

    private ScreeningResultResponse toResponse(ScreeningResult r) {
        return ScreeningResultResponse.builder()
                .id(r.getId())
                .applicationId(r.getApplicationId())
                .jobId(r.getJobId())
                .applicantEmail(r.getApplicantEmail())
                .applicantName(r.getApplicantName())
                .resumeUrl(r.getResumeUrl())
                .resumeFileName(r.getResumeFileName())
                .skillsScore(r.getSkillsScore())
                .experienceScore(r.getExperienceScore())
                .keywordsScore(r.getKeywordsScore())
                .totalScore(r.getTotalScore())
                .matchedSkills(r.getMatchedSkills())
                .matchedKeywords(r.getMatchedKeywords())
                .extractedExperience(r.getExtractedExperience())
                .jobRequiredSkills(r.getJobRequiredSkills())
                .jobRequiredExperience(r.getJobRequiredExperience())
                .screeningStatus(r.getScreeningStatus())
                .screenedAt(r.getScreenedAt())
                .build();
    }

    private record ScreeningScore(double skillsScore,
                                  double experienceScore,
                                  double keywordsScore,
                                  double totalScore,
                                  String matchedSkills,
                                  String matchedKeywords,
                                  int extractedExperience) {}

    private record SkillsResult(double score,
                                String matchedSkills) {}

    private record ExperienceResult(double score,
                                    int extractedExperience) {}

    private record KeywordsResult(double score,
                                  String matchedKeywords) {}
}
