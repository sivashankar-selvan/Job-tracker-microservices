package com.jobtracker.jobservice.repository;

import com.jobtracker.jobservice.entity.StatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StatusHistoryRepository extends JpaRepository<StatusHistory, Long> {

    List<StatusHistory> findByApplicationIdOrderByChangedAtDesc(Long id);

    void deleteByApplicationId(Long id);
}
