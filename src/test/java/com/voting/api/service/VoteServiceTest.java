package com.voting.api.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VoteServiceTest {

    @Mock
    private VoteRepository voteRepository;

    @Mock
    private VoterRepository voterRepository;

    @Mock
    private CandidateRepository candidateRepository;

    private VoteService voteService;

    @BeforeEach
    void setUp() {
        voteService = new VoteService(voteRepository, voterRepository, candidateRepository, new VoteMapper());
    }

    @Test
    void castVote_success_updatesVoterIncrementsCandidateAndSavesVote() {
        Voter voter = new Voter("Ana", "ana@mail.com");
        voter.setId(1L);
        Candidate candidate = new Candidate("Laura", "Verde");
        candidate.setId(2L);

        when(voterRepository.findById(1L)).thenReturn(Optional.of(voter));
        when(candidateRepository.findById(2L)).thenReturn(Optional.of(candidate));
        when(voterRepository.markAsVotedIfNotVoted(1L)).thenReturn(1);
        when(candidateRepository.incrementVotes(2L)).thenReturn(1);
        when(voterRepository.getReferenceById(1L)).thenReturn(voter);
        when(candidateRepository.getReferenceById(2L)).thenReturn(candidate);
        when(voteRepository.saveAndFlush(any(Vote.class))).thenAnswer(inv -> {
            Vote v = inv.getArgument(0);
            v.setId(100L);
            v.setCreatedAt(Instant.now());
            return v;
        });

        VoteResponse response = voteService.castVote(new CastVoteRequest(1L, 2L));

        assertThat(response.id()).isEqualTo(100L);
        assertThat(response.voterId()).isEqualTo(1L);
        assertThat(response.candidateId()).isEqualTo(2L);
        verify(candidateRepository).incrementVotes(2L);
        verify(voteRepository).saveAndFlush(any(Vote.class));
    }

    @Test
    void castVote_voterNotFound_throwsNotFound() {
        when(voterRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> voteService.castVote(new CastVoteRequest(1L, 2L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void castVote_candidateNotFound_throwsNotFound() {
        Voter voter = new Voter("Ana", "ana@mail.com");
        voter.setId(1L);
        when(voterRepository.findById(1L)).thenReturn(Optional.of(voter));
        when(candidateRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> voteService.castVote(new CastVoteRequest(1L, 2L)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void castVote_alreadyVotedAtomicUpdateZeroRows_throwsConflict() {
        Voter voter = new Voter("Ana", "ana@mail.com");
        voter.setId(1L);
        Candidate candidate = new Candidate("Laura", "Verde");
        candidate.setId(2L);

        when(voterRepository.findById(1L)).thenReturn(Optional.of(voter));
        when(candidateRepository.findById(2L)).thenReturn(Optional.of(candidate));
        when(voterRepository.markAsVotedIfNotVoted(1L)).thenReturn(0);

        assertThatThrownBy(() -> voteService.castVote(new CastVoteRequest(1L, 2L)))
                .isInstanceOf(ConflictException.class);

        verify(candidateRepository, never()).incrementVotes(any());
        verify(voteRepository, never()).saveAndFlush(any());
    }

    @Test
    void castVote_uniqueConstraintViolation_throwsConflict() {
        Voter voter = new Voter("Ana", "ana@mail.com");
        voter.setId(1L);
        Candidate candidate = new Candidate("Laura", "Verde");
        candidate.setId(2L);

        when(voterRepository.findById(1L)).thenReturn(Optional.of(voter));
        when(candidateRepository.findById(2L)).thenReturn(Optional.of(candidate));
        when(voterRepository.markAsVotedIfNotVoted(1L)).thenReturn(1);
        when(voterRepository.getReferenceById(1L)).thenReturn(voter);
        when(candidateRepository.getReferenceById(2L)).thenReturn(candidate);
        when(voteRepository.saveAndFlush(any(Vote.class)))
                .thenThrow(new DataIntegrityViolationException("uk_votes_voter_id"));

        assertThatThrownBy(() -> voteService.castVote(new CastVoteRequest(1L, 2L)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void getStatistics_withVotes_computesExactBigDecimalPercentagesAndIncludesZeroVoteCandidates() {
        Candidate c1 = new Candidate("Laura", "Verde");
        c1.setId(1L);
        c1.setVotes(2L);

        Candidate c2 = new Candidate("Pedro", "Azul");
        c2.setId(2L);
        c2.setVotes(1L);

        Candidate c3 = new Candidate("Sofía", null);
        c3.setId(3L);
        c3.setVotes(0L);

        when(candidateRepository.findAllByOrderByVotesDescIdAsc()).thenReturn(List.of(c1, c2, c3));
        when(voterRepository.countByHasVotedTrue()).thenReturn(3L);

        VotingStatisticsResponse stats = voteService.getStatistics();

        assertThat(stats.totalVotes()).isEqualTo(3L);
        assertThat(stats.totalVotersWhoVoted()).isEqualTo(3L);
        assertThat(stats.candidates()).hasSize(3);
        assertThat(stats.candidates().get(0).percentage()).isEqualByComparingTo(new BigDecimal("66.67"));
        assertThat(stats.candidates().get(1).percentage()).isEqualByComparingTo(new BigDecimal("33.33"));
        assertThat(stats.candidates().get(2).percentage()).isEqualByComparingTo(new BigDecimal("0.00"));
    }

    @Test
    void getStatistics_zeroVotes_avoidsDivisionByZero() {
        Candidate c1 = new Candidate("Laura", "Verde");
        c1.setId(1L);
        c1.setVotes(0L);

        when(candidateRepository.findAllByOrderByVotesDescIdAsc()).thenReturn(List.of(c1));
        when(voterRepository.countByHasVotedTrue()).thenReturn(0L);

        VotingStatisticsResponse stats = voteService.getStatistics();

        assertThat(stats.totalVotes()).isZero();
        assertThat(stats.totalVotersWhoVoted()).isZero();
        assertThat(stats.candidates()).hasSize(1);
        assertThat(stats.candidates().get(0).percentage()).isEqualByComparingTo(new BigDecimal("0.00"));
    }
}
