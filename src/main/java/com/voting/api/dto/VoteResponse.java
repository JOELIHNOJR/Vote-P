package com.voting.api.dto;

import java.time.Instant;

public record VoteResponse(
        Long id,
        Long voterId,
        Long candidateId,
        Instant createdAt
) {
}
