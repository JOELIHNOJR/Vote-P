package com.voting.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CastVoteRequest(
        @NotNull(message = "voter_id is required")
        @Positive(message = "voter_id must be positive")
        Long voterId,

        @NotNull(message = "candidate_id is required")
        @Positive(message = "candidate_id must be positive")
        Long candidateId
) {
}
