package com.jobtracker.jobservice.util;

import com.jobtracker.jobservice.entity.ApplicationStatus;
import com.jobtracker.jobservice.exception.InvalidStatusTransitionException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class StatusTransitionValidator {

    private static final Map<ApplicationStatus, List<ApplicationStatus>> ALLOWED_TRANSITIONS = Map.of(
            ApplicationStatus.SAVED, List.of(ApplicationStatus.APPLIED),
            ApplicationStatus.APPLIED, List.of(ApplicationStatus.SCREENING, ApplicationStatus.REJECTED),
            ApplicationStatus.SCREENING, List.of(ApplicationStatus.INTERVIEW, ApplicationStatus.REJECTED),
            ApplicationStatus.INTERVIEW, List.of(ApplicationStatus.OFFER, ApplicationStatus.REJECTED),
            ApplicationStatus.OFFER, List.of(ApplicationStatus.ACCEPTED, ApplicationStatus.REJECTED),
            ApplicationStatus.ACCEPTED, List.of(),
            ApplicationStatus.REJECTED, List.of()
    );

    public void validate(ApplicationStatus current, ApplicationStatus next) {
        if (current == next) {
            return; // allowed to not change status technically, though depends on use case. We'll allow it or it's checked earlier.
        }
        
        List<ApplicationStatus> allowed = ALLOWED_TRANSITIONS.getOrDefault(current, List.of());
        if (!allowed.contains(next)) {
            throw new InvalidStatusTransitionException(
                    String.format("Invalid status transition from %s to %s", current, next)
            );
        }
    }
}
