package com.jobtracker.jobservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class StatsResponse {

    private int totalApplications;
    private Map<String, Long> byStatus;
    private String interviewRate;
    private String offerRate;
    private String mostAppliedRole;
    private int thisWeekApplications;
}
