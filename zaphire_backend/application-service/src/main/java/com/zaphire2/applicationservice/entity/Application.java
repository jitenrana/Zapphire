package com.zaphire2.applicationservice.entity;

import com.zaphire2.applicationservice.enums.ApplicationStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "applications", indexes = {
        @Index(name = "idx_app_job", columnList = "jobId"),
        @Index(name = "idx_app_user", columnList = "applicantEmail"),
        @Index(name = "idx_app_status", columnList = "status"),
        @Index(name = "idx_app_recruiter", columnList = "recruiterEmail")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long jobId;

    @Column(nullable = false)
    private String jobTitle;

    @Column(nullable = false)
    private String companyName;

    @Column(length = 500)
    private String applicantEmail;

    @Column(nullable = false)
    private String recruiterEmail;

    @Column(nullable = false)
    private String applicantName;

    @Column(nullable = false)
    private String mobileNumber;

    @Column
    private String address;

    @Column
    private String city;

    @Column
    private String linkedinUrl;

    @Column(nullable = false)
    private Integer totalExperience;

    @Column(nullable = false)
    private String skills;

    @Column
    private String currentCompany;

    @Column
    private String currentDesignation;

    @Column
    private Double currentCTC;

    @Column
    private Double expectedCTC;

    @Column
    private String noticePeriod;

    @Column(length = 1000)
    private String resumeUrl;

    @Column(length = 500)
    private String resumeFileName;

    @Column(length = 1000)
    private String coverLetter;

    // Application Status
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status;

    @Column
    private String adminRemarks;

    @Column
    private Double screeningScore;

    @Column(nullable = false, updatable = false)
    private LocalDateTime appliedAt;

    @Column
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime lastStageChangedAt;

    @PrePersist
    public void prePersist() {
        this.appliedAt = LocalDateTime.now();
        this.status = ApplicationStatus.APPLIED;
        this.lastStageChangedAt = this.appliedAt;
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
