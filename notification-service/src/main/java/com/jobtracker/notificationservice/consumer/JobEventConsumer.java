package com.jobtracker.notificationservice.consumer;

import com.jobtracker.notificationservice.events.JobEvent;
import com.jobtracker.notificationservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class JobEventConsumer {

    private final EmailService emailService;

    @KafkaListener(
            topics = "job-status-events",
            groupId = "notification-service-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeJobEvent(JobEvent event, Acknowledgment acknowledgment) {
        log.info("Received event: {} for {} - {}", event.getEventType(), event.getCompanyName(), event.getUserEmail());
        
        try {
            if ("STATUS_CHANGED".equals(event.getEventType())) {
                emailService.sendStatusChangedEmail(event);
            } else if ("REMINDER_SET".equals(event.getEventType())) {
                emailService.sendReminderEmail(event);
            }
            
            acknowledgment.acknowledge();
            log.debug("Acknowledgment sent for event: {}", event.getEventType());
        } catch (Exception e) {
            log.error("Error processing JobEvent: {}. Error: {}", event.getEventType(), e.getMessage());
            // Re-throw to trigger Kafka retry mechanism (and eventually DLQ)
            throw e;
        }
    }

    @KafkaListener(
            topics = "job-status-events-DLQ",
            groupId = "notification-dlq-group",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeDLQ(JobEvent event) {
        log.error("DEAD LETTER: Failed to process event: {} for application ID: {}", event.getEventType(), event.getApplicationId());
    }
}
