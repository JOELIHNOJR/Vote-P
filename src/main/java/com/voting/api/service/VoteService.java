package com.voting.api.service;

import com.voting.api.dto.CandidateStatisticsResponse;
import com.voting.api.dto.CastVoteRequest;
import com.voting.api.dto.VoteResponse;
import com.voting.api.dto.VotingStatisticsResponse;
import com.voting.api.entity.Candidate;
import com.voting.api.entity.Vote;
import com.voting.api.entity.Voter;
import com.voting.api.exception.ConflictException;
import com.voting.api.exception.ResourceNotFoundException;
import com.voting.api.mapper.VoteMapper;
import com.voting.api.repository.CandidateRepository;
import com.voting.api.repository.VoteRepository;
import com.voting.api.repository.VoterRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class VoteService {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal ZERO_PERCENT = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final VoteRepository voteRepository;
    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;
    private final VoteMapper voteMapper;

    public VoteService(
            VoteRepository voteRepository,
            VoterRepository voterRepository,
            CandidateRepository candidateRepository,
            VoteMapper voteMapper
    ) {
        this.voteRepository = voteRepository;
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
        this.voteMapper = voteMapper;
    }

    @Transactional
    public VoteResponse castVote(CastVoteRequest request) {
        Voter voter = voterRepository.findById(request.voterId())
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with id: " + request.voterId()));

        Candidate candidate = candidateRepository.findById(request.candidateId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + request.candidateId()));

        int updatedVoterRows = voterRepository.markAsVotedIfNotVoted(voter.getId());
        if (updatedVoterRows == 0) {
            throw new ConflictException("Voter with id " + voter.getId() + " has already voted");
        }

        candidateRepository.incrementVotes(candidate.getId());

        Vote vote = new Vote(
                voterRepository.getReferenceById(voter.getId()),
                candidateRepository.getReferenceById(candidate.getId())
        );

        try {
            Vote saved = voteRepository.saveAndFlush(vote);
            return voteMapper.toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("Voter with id " + voter.getId() + " has already voted");
        }
    }

    @Transactional(readOnly = true)
    public List<VoteResponse> getAllVotes() {
        return voteRepository.findAllWithRelations().stream()
                .map(voteMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VotingStatisticsResponse getStatistics() {
        List<Candidate> candidates = candidateRepository.findAllByOrderByVotesDescIdAsc();
        long totalVotes = candidates.stream()
                .mapToLong(Candidate::getVotes)
                .sum();
        long totalVotersWhoVoted = voterRepository.countByHasVotedTrue();

        List<CandidateStatisticsResponse> candidateStats = candidates.stream()
                .map(candidate -> new CandidateStatisticsResponse(
                        candidate.getId(),
                        candidate.getName(),
                        candidate.getParty(),
                        candidate.getVotes(),
                        calculatePercentage(candidate.getVotes(), totalVotes)
                ))
                .toList();

        return new VotingStatisticsResponse(totalVotersWhoVoted, totalVotes, candidateStats);
    }

    private BigDecimal calculatePercentage(long votes, long totalVotes) {
        if (totalVotes == 0) {
            return ZERO_PERCENT;
        }
        return BigDecimal.valueOf(votes)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(totalVotes), 2, RoundingMode.HALF_UP);
    }
}
