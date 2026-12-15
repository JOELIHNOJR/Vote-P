package com.voting.api.mapper;

import com.voting.api.dto.CandidateResponse;
import com.voting.api.entity.Candidate;
import org.springframework.stereotype.Component;

@Component
public class CandidateMapper {

    public CandidateResponse toResponse(Candidate candidate) {
        return new CandidateResponse(
                candidate.getId(),
                candidate.getName(),
                candidate.getParty(),
                candidate.getVotes()
        );
    }
}
