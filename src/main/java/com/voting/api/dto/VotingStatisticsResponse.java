package com.voting.api.dto;

import java.util.List;

public record VotingStatisticsResponse(
        long totalVotersWhoVoted,
        long totalVotes,
        List<CandidateStatisticsResponse> candidates
) {
}
