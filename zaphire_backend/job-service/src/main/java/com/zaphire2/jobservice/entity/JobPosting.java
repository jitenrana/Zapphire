package com.zaphire2.jobservice.entity;

import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.WorkMode;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "job_postings", indexes = {
        @Index(name = "idx_job_status", columnList = "status"),
        @Index(name = "idx_job_created", columnList = "createdAt"),
        @Index(name = "idx_job_company", columnList = "companyName"),
        @Index(name = "idx_job_posted_by", columnList = "postedBy")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false)
    private String companyName;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private String department;

    @Column(nullable = false)
    private String requiredSkills;

    @Column(length = 1000)
    private String preferredSkills;

    @Column(nullable = false)
    private Integer experienceRequired;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmploymentType employmentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WorkMode workMode;

    @Column
    private Double minSalary;

    @Column
    private Double maxSalary;

    @Column(nullable = false)
    private Integer openings;

    @Column
    private LocalDateTime applicationDeadline;

    @Column(length = 2000)
    private String benefits;

    @Column(length = 2000)
    private String interviewProcess;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private JobStatus status;

    @Column(nullable = false)
    private String postedBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @Column
    private LocalDateTime closedAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = JobStatus.OPEN;
        }
        if (this.openings == null) {
            this.openings = 1;
        }
    }

    @PreUpdate
    public void preUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
