package com.zaphire2.applicationservice.repository;

import com.zaphire2.applicationservice.entity.Application;
import com.zaphire2.applicationservice.enums.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, Long> {

    // Check duplicate application
    boolean existsByJobIdAndApplicantEmail(Long jobId, String applicantEmail);

    Optional<Application> findByJobIdAndApplicantEmail(Long jobId,
                                                       String applicantEmail);

    // Get all applications for a job (Admin)
    Page<Application> findByJobId(Long jobId, Pageable pageable);

    // Get all applications by a user
    Page<Application> findByApplicantEmail(String email, Pageable pageable);

    Page<Application> findByRecruiterEmail(String recruiterEmail,
                                           Pageable pageable);

    Page<Application> findByRecruiterEmailAndStatus(String recruiterEmail,
                                                    ApplicationStatus status,
                                                    Pageable pageable);

    // Get applications by status for a job
    Page<Application> findByJobIdAndStatus(Long jobId,
                                           ApplicationStatus status, Pageable pageable);

    // Find specific application
    Optional<Application> findByIdAndApplicantEmail(Long id, String email);

    // Cascade delete — when user account deleted
    @Modifying
    @Query("DELETE FROM Application a WHERE a.applicantEmail = :email")
    void deleteAllByApplicantEmail(@Param("email") String email);

    // Cascade delete — when job is deleted
    @Modifying
    @Query("DELETE FROM Application a WHERE a.jobId = :jobId")
    void deleteAllByJobId(@Param("jobId") Long jobId);

    // Count applications per job
    long countByJobId(Long jobId);

    List<Application> findAllByJobId(Long jobId);

    long countByRecruiterEmail(String recruiterEmail);

    long countByRecruiterEmailAndStatus(String recruiterEmail,
                                        ApplicationStatus status);
}
