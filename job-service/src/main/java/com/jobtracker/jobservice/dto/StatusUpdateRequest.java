package com.jobtracker.jobservice.dto;

import com.jobtracker.jobservice.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatusUpdateRequest {

    @NotNull(message = "New status is required")
    private ApplicationStatus newStatus;

    private String note;
}
