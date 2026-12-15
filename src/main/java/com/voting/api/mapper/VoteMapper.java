package com.voting.api.mapper;

import com.voting.api.dto.VoteResponse;
import com.voting.api.entity.Vote;
import org.springframework.stereotype.Component;

@Component
public class VoteMapper {

    public VoteResponse toResponse(Vote vote) {
        return new VoteResponse(
                vote.getId(),
                vote.getVoter().getId(),
                vote.getCandidate().getId(),
                vote.getCreatedAt()
        );
    }
}
