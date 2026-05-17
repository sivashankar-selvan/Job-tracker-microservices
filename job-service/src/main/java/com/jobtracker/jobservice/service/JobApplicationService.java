package com.jobtracker.jobservice.service;

import com.jobtracker.jobservice.dto.*;
import com.jobtracker.jobservice.entity.ApplicationStatus;
import com.jobtracker.jobservice.entity.JobApplication;
import com.jobtracker.jobservice.entity.StatusHistory;
import com.jobtracker.jobservice.events.JobEventPublisher;
import com.jobtracker.jobservice.exception.ResourceNotFoundException;
import com.jobtracker.jobservice.repository.JobApplicationRepository;
import com.jobtracker.jobservice.repository.StatusHistoryRepository;
import com.jobtracker.jobservice.util.StatusTransitionValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class JobApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final StatusHistoryRepository statusHistoryRepository;
    private final StatusTransitionValidator statusTransitionValidator;
    private final JobEventPublisher jobEventPublisher;

    private String getUserEmail() {
        return SecurityContextHolder.getContext().getAuthentication().getName();
    }

    @Transactional
    public JobApplicationResponse createApplication(JobApplicationRequest request) {
        String userEmail = getUserEmail();

        JobApplication app = JobApplication.builder()
                .userEmail(userEmail)
                .companyName(request.getCompanyName())
                .role(request.getRole())
                .status(ApplicationStatus.SAVED)
                .appliedDate(request.getAppliedDate())
                .notes(request.getNotes())
                .reminderDate(request.getReminderDate())
                .build();

        app = jobApplicationRepository.save(app);

        saveStatusHistory(app, null, ApplicationStatus.SAVED, "Initial application created");

        return mapToResponse(app);
    }

    public Page<JobApplicationResponse> getAllApplications(ApplicationStatus status, int page, int size) {
        String userEmail = getUserEmail();
        Pageable pageable = PageRequest.of(page, size);

        Page<JobApplication> applications;
        if (status != null) {
            applications = jobApplicationRepository.findByUserEmailAndStatus(userEmail, status, pageable);
        } else {
            applications = jobApplicationRepository.findByUserEmail(userEmail, pageable);
        }

        return applications.map(this::mapToResponse);
    }

    public JobApplicationResponse getApplicationById(Long id) {
        JobApplication app = getApplicationEntity(id);
        return mapToResponse(app);
    }

    @Transactional
    public JobApplicationResponse updateApplication(Long id, JobApplicationRequest request) {
        JobApplication app = getApplicationEntity(id);

        boolean reminderChanged = request.getReminderDate() != null && !request.getReminderDate().equals(app.getReminderDate());

        app.setCompanyName(request.getCompanyName());
        app.setRole(request.getRole());
        app.setAppliedDate(request.getAppliedDate());
        app.setNotes(request.getNotes());
        app.setReminderDate(request.getReminderDate());

        app = jobApplicationRepository.save(app);

        if (reminderChanged) {
            jobEventPublisher.publishReminderSet(app);
        }

        return mapToResponse(app);
    }

    @Transactional
    public JobApplicationResponse updateStatus(Long id, StatusUpdateRequest request) {
        JobApplication app = getApplicationEntity(id);
        ApplicationStatus oldStatus = app.getStatus();
        ApplicationStatus newStatus = request.getNewStatus();

        statusTransitionValidator.validate(oldStatus, newStatus);

        app.setStatus(newStatus);
        app = jobApplicationRepository.save(app);

        saveStatusHistory(app, oldStatus, newStatus, request.getNote());

        if (newStatus == ApplicationStatus.INTERVIEW || newStatus == ApplicationStatus.OFFER || newStatus == ApplicationStatus.ACCEPTED) {
            jobEventPublisher.publishStatusChanged(app, newStatus);
        }

        return mapToResponse(app);
    }

    @Transactional
    public void deleteApplication(Long id) {
        JobApplication app = getApplicationEntity(id);
        statusHistoryRepository.deleteByApplicationId(app.getId());
        jobApplicationRepository.delete(app);
    }

    public List<StatusHistoryResponse> getStatusHistory(Long id) {
        JobApplication app = getApplicationEntity(id);
        List<StatusHistory> history = statusHistoryRepository.findByApplicationIdOrderByChangedAtDesc(app.getId());
        return history.stream().map(this::mapToHistoryResponse).collect(Collectors.toList());
    }

    public StatsResponse getStats() {
        String userEmail = getUserEmail();
        List<JobApplication> applications = jobApplicationRepository.findByUserEmail(userEmail);

        int total = applications.size();
        
        Map<String, Long> byStatus = applications.stream()
                .collect(Collectors.groupingBy(app -> app.getStatus().name(), Collectors.counting()));

        long interviews = byStatus.getOrDefault(ApplicationStatus.INTERVIEW.name(), 0L) +
                byStatus.getOrDefault(ApplicationStatus.OFFER.name(), 0L) +
                byStatus.getOrDefault(ApplicationStatus.ACCEPTED.name(), 0L);
        
        long offers = byStatus.getOrDefault(ApplicationStatus.OFFER.name(), 0L) +
                byStatus.getOrDefault(ApplicationStatus.ACCEPTED.name(), 0L);

        String interviewRate = total > 0 ? String.format("%.1f%%", (interviews * 100.0) / total) : "0.0%";
        String offerRate = interviews > 0 ? String.format("%.1f%%", (offers * 100.0) / interviews) : "0.0%";

        String mostAppliedRole = applications.stream()
                .collect(Collectors.groupingBy(JobApplication::getRole, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("N/A");

        LocalDate startOfWeek = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int thisWeek = (int) applications.stream()
                .filter(app -> app.getCreatedAt() != null && !app.getCreatedAt().toLocalDate().isBefore(startOfWeek))
                .count();

        return StatsResponse.builder()
                .totalApplications(total)
                .byStatus(byStatus)
                .interviewRate(interviewRate)
                .offerRate(offerRate)
                .mostAppliedRole(mostAppliedRole)
                .thisWeekApplications(thisWeek)
                .build();
    }

    private JobApplication getApplicationEntity(Long id) {
        String userEmail = getUserEmail();
        JobApplication app = jobApplicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job application not found"));
        
        if (!app.getUserEmail().equals(userEmail)) {
            throw new ResourceNotFoundException("Job application not found"); // Masking unauthorized access as not found
        }
        return app;
    }

    private void saveStatusHistory(JobApplication app, ApplicationStatus oldStatus, ApplicationStatus newStatus, String note) {
        StatusHistory history = StatusHistory.builder()
                .application(app)
                .oldStatus(oldStatus)
                .newStatus(newStatus)
                .note(note)
                .build();
        statusHistoryRepository.save(history);
    }

    private JobApplicationResponse mapToResponse(JobApplication app) {
        return JobApplicationResponse.builder()
                .id(app.getId())
                .userEmail(app.getUserEmail())
                .companyName(app.getCompanyName())
                .role(app.getRole())
                .status(app.getStatus())
                .appliedDate(app.getAppliedDate())
                .notes(app.getNotes())
                .reminderDate(app.getReminderDate())
                .createdAt(app.getCreatedAt())
                .lastUpdated(app.getLastUpdated())
                .build();
    }

    private StatusHistoryResponse mapToHistoryResponse(StatusHistory history) {
        return StatusHistoryResponse.builder()
                .id(history.getId())
                .oldStatus(history.getOldStatus())
                .newStatus(history.getNewStatus())
                .changedAt(history.getChangedAt())
                .note(history.getNote())
                .build();
    }
}
