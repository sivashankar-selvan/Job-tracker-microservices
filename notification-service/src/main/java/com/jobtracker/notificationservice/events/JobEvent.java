package com.jobtracker.notificationservice.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class JobEvent {
    private String eventType;
    private String userEmail;
    private String companyName;
    private String role;
    private String newStatus;
    private String reminderDate;
    private Long applicationId;
    private String occurredAt;
}
