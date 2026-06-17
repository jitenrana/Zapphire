package com.zaphire2.screeningservice.dto;

import com.zaphire2.screeningservice.entity.ScreeningResult;
import lombok.*;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScreeningResultResponse {
    private Long id;
    private Long applicationId;
    private Long jobId;
    private String applicantEmail;
    private String applicantName;
    private String resumeUrl;
    private String resumeFileName;
    private Double skillsScore;
    private Double preferredSkillsScore;
    private Double experienceScore;
    private Double keywordsScore;
    private Double totalScore;
    private String matchedSkills;
    private String matchedKeywords;
    private Integer extractedExperience;
    private String jobRequiredSkills;
    private Integer jobRequiredExperience;
    private String recommendation;
    private ScreeningResult.ScreeningStatus screeningStatus;
    private LocalDateTime screenedAt;
}
