package com.zaphire2.jobservice.repository;

import com.zaphire2.jobservice.entity.JobPosting;
import com.zaphire2.jobservice.enums.EmploymentType;
import com.zaphire2.jobservice.enums.JobStatus;
import com.zaphire2.jobservice.enums.WorkMode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {

    // Pagination — avoids N+1
    Page<JobPosting> findByStatus(JobStatus status, Pageable pageable);

    // Search by keyword in title or description
    @Query("SELECT j FROM JobPosting j WHERE j.status = :status " +
            "AND (LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(j.companyName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<JobPosting> searchByKeyword(@Param("status") JobStatus status,
                                     @Param("keyword") String keyword,
                                     Pageable pageable);
    // Search by location
    Page<JobPosting> findByStatusAndLocationContainingIgnoreCase(
            JobStatus status, String location, Pageable pageable);

    // Search by location and keyword combined
    @Query("SELECT j FROM JobPosting j WHERE j.status = :status " +
            "AND LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')) " +
            "AND (LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
            "OR LOWER(j.companyName) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    Page<JobPosting> searchByLocationAndKeyword(
            @Param("status") JobStatus status,
            @Param("location") String location,
            @Param("keyword") String keyword,
            Pageable pageable);

    // Search by department
    Page<JobPosting> findByStatusAndDepartmentContainingIgnoreCase(
            JobStatus status, String department, Pageable pageable);

    @Query("""
            SELECT j FROM JobPosting j
            WHERE j.status = :status
              AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
              AND (:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(j.summary) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(j.companyName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:department IS NULL OR LOWER(j.department) LIKE LOWER(CONCAT('%', :department, '%')))
              AND (:employmentType IS NULL OR j.employmentType = :employmentType)
              AND (:workMode IS NULL OR j.workMode = :workMode)
            """)
    Page<JobPosting> filterJobs(@Param("status") JobStatus status,
                                @Param("location") String location,
                                @Param("keyword") String keyword,
                                @Param("department") String department,
                                @Param("employmentType") EmploymentType employmentType,
                                @Param("workMode") WorkMode workMode,
                                Pageable pageable);

    Page<JobPosting> findByPostedBy(String postedBy, Pageable pageable);
    long countByStatus(JobStatus status);
}
