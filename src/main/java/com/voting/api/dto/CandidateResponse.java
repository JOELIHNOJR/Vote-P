package com.voting.api.dto;

public record CandidateResponse(
        Long id,
        String name,
        String party,
        long votes
) {
}
