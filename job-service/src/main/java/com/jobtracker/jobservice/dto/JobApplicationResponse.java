package com.jobtracker.jobservice.dto;

import com.jobtracker.jobservice.entity.ApplicationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class JobApplicationResponse {

    private Long id;
    private String userEmail;
    private String companyName;
    private String role;
    private ApplicationStatus status;
    private LocalDate appliedDate;
    private String notes;
    private LocalDate reminderDate;
    private LocalDateTime createdAt;
    private LocalDateTime lastUpdated;
}
