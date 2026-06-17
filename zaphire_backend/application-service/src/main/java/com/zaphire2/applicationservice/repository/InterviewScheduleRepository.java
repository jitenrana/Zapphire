package com.zaphire2.applicationservice.repository;

import com.zaphire2.applicationservice.entity.InterviewSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewScheduleRepository
        extends JpaRepository<InterviewSchedule, Long> {
    Page<InterviewSchedule> findByApplicationId(Long applicationId,
                                                Pageable pageable);
}
