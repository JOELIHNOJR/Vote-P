package com.voting.api.dto;

import java.math.BigDecimal;

public record CandidateStatisticsResponse(
        Long candidateId,
        String name,
        String party,
        long votes,
        BigDecimal percentage
) {
}
