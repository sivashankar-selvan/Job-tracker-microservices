package com.jobtracker.jobservice.repository;

import com.jobtracker.jobservice.entity.ApplicationStatus;
import com.jobtracker.jobservice.entity.JobApplication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    Page<JobApplication> findByUserEmail(String email, Pageable pageable);

    Page<JobApplication> findByUserEmailAndStatus(String email, ApplicationStatus status, Pageable pageable);

    List<JobApplication> findByUserEmail(String email);

    List<JobApplication> findByReminderDate(LocalDate date);
}
