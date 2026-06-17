package com.zaphire2.applicationservice.repository;

import com.zaphire2.applicationservice.entity.ApplicationActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationActivityRepository
        extends JpaRepository<ApplicationActivity, Long> {
    Page<ApplicationActivity> findByApplicationId(Long applicationId,
                                                  Pageable pageable);
}
