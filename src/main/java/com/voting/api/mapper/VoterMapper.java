package com.voting.api.mapper;

import com.voting.api.dto.VoterResponse;
import com.voting.api.entity.Voter;
import org.springframework.stereotype.Component;

@Component
public class VoterMapper {

    public VoterResponse toResponse(Voter voter) {
        return new VoterResponse(
                voter.getId(),
                voter.getName(),
                voter.getEmail(),
                voter.isHasVoted()
        );
    }
}
