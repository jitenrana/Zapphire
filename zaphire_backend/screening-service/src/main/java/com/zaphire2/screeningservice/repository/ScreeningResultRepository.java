package com.zaphire2.screeningservice.repository;

import com.zaphire2.screeningservice.entity.ScreeningResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScreeningResultRepository
        extends JpaRepository<ScreeningResult, Long> {

    // Get all results for a job ranked by score
    Page<ScreeningResult> findByJobIdOrderByTotalScoreDesc(
            Long jobId, Pageable pageable);

    // Get result by application ID
    Optional<ScreeningResult> findByApplicationId(Long applicationId);

    // Check if already screened
    boolean existsByApplicationId(Long applicationId);

    // Get top candidates above threshold
    @Query("SELECT s FROM ScreeningResult s WHERE s.jobId = :jobId " +
            "AND s.totalScore >= :minScore " +
            "ORDER BY s.totalScore DESC")
    Page<ScreeningResult> findTopCandidates(
            @Param("jobId") Long jobId,
            @Param("minScore") Double minScore,
            Pageable pageable);

    // Count screened for a job
    long countByJobId(Long jobId);

    // Get results by screening status
    Page<ScreeningResult> findByJobIdAndScreeningStatus(
            Long jobId,
            ScreeningResult.ScreeningStatus status,
            Pageable pageable);
}