package com.zaphire2.applicationservice.repository;

import com.zaphire2.applicationservice.entity.SavedJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {
    boolean existsByCandidateEmailAndJobId(String candidateEmail,
                                           Long jobId);

    Optional<SavedJob> findByCandidateEmailAndJobId(String candidateEmail,
                                                    Long jobId);

    Page<SavedJob> findByCandidateEmail(String candidateEmail,
                                        Pageable pageable);

    void deleteByCandidateEmailAndJobId(String candidateEmail,
                                        Long jobId);
}
