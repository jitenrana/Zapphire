package com.zaphire2.screeningservice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "screening_results", indexes = {
        @Index(name = "idx_screening_job", columnList = "jobId"),
        @Index(name = "idx_screening_app", columnList = "applicationId"),
        @Index(name = "idx_screening_score", columnList = "totalScore")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScreeningResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long applicationId;

    @Column(nullable = false)
    private Long jobId;

    @Column(nullable = false)
    private String applicantEmail;

    @Column(nullable = false)
    private String applicantName;

    @Column(nullable = false, length = 1000)
    private String resumeUrl;

    @Column(nullable = false)
    private String resumeFileName;

    // Scoring breakdown
    @Column(nullable = false)
    private Double skillsScore;      // out of 50

    @Column(nullable = false)
    private Double preferredSkillsScore; // out of 15

    @Column(nullable = false)
    private Double experienceScore;  // out of 20

    @Column(nullable = false)
    private Double keywordsScore;    // out of 15

    @Column(nullable = false)
    private Double totalScore;       // out of 100

    // Matched details
    @Column(length = 1000)
    private String matchedSkills;

    @Column(length = 1000)
    private String matchedKeywords;

    @Column
    private Integer extractedExperience;

    // Job requirements used for scoring
    @Column(nullable = false, length = 1000)
    private String jobRequiredSkills;

    @Column(nullable = false)
    private Integer jobRequiredExperience;

    @Column(length = 2000)
    private String recommendation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ScreeningStatus screeningStatus;

    @Column(nullable = false, updatable = false)
    private LocalDateTime screenedAt;

    @PrePersist
    public void prePersist() {
        this.screenedAt = LocalDateTime.now();
    }

    public enum ScreeningStatus {
        EXCELLENT,    // 80-100
        GOOD,         // 60-79
        AVERAGE,      // 40-59
        POOR          // below 40
    }
}
