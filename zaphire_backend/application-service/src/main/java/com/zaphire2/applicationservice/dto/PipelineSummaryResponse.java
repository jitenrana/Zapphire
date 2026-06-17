package com.zaphire2.applicationservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PipelineSummaryResponse {
    private long totalApplications;
    private long applied;
    private long underReview;
    private long screeningCompleted;
    private long shortlisted;
    private long interviewsScheduled;
    private long interviewsCompleted;
    private long offered;
    private long hired;
    private long rejected;
    private long withdrawn;
}
