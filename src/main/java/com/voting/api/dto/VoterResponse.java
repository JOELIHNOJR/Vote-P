package com.voting.api.dto;

public record VoterResponse(
        Long id,
        String name,
        String email,
        boolean hasVoted
) {
}
