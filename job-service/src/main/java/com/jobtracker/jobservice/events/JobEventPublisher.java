package com.jobtracker.jobservice.events;

import com.jobtracker.jobservice.entity.ApplicationStatus;
import com.jobtracker.jobservice.entity.JobApplication;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobEventPublisher {

    private final KafkaTemplate<String, JobEvent> kafkaTemplate;

    @Value("${kafka.topic.job-events}")
    private String topicName;

    public void publishStatusChanged(JobApplication app, ApplicationStatus newStatus) {
        JobEvent event = JobEvent.builder()
                .eventType("STATUS_CHANGED")
                .userEmail(app.getUserEmail())
                .companyName(app.getCompanyName())
                .role(app.getRole())
                .newStatus(newStatus != null ? newStatus.name() : null)
                .applicationId(app.getId())
                .occurredAt(java.time.Instant.now().toString())
                .build();

        kafkaTemplate.send(topicName, String.valueOf(app.getId()), event);
        log.info("Published STATUS_CHANGED event for {}", app.getCompanyName());
    }

    public void publishReminderSet(JobApplication app) {
        JobEvent event = JobEvent.builder()
                .eventType("REMINDER_SET")
                .userEmail(app.getUserEmail())
                .companyName(app.getCompanyName())
                .role(app.getRole())
                .reminderDate(app.getReminderDate() != null ? app.getReminderDate().format(DateTimeFormatter.ISO_LOCAL_DATE) : null)
                .applicationId(app.getId())
                .occurredAt(java.time.Instant.now().toString())
                .build();

        kafkaTemplate.send(topicName, String.valueOf(app.getId()), event);
        log.info("Published REMINDER_SET event for {}", app.getCompanyName());
    }
}
