package com.voting.api.service;

import com.voting.api.dto.CandidateResponse;
import com.voting.api.dto.CreateCandidateRequest;
import com.voting.api.entity.Candidate;
import com.voting.api.exception.ConflictException;
import com.voting.api.mapper.CandidateMapper;
import com.voting.api.repository.CandidateRepository;
import com.voting.api.repository.VoterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    @Mock
    private CandidateRepository candidateRepository;

    @Mock
    private VoterRepository voterRepository;

    private CandidateService candidateService;

    @BeforeEach
    void setUp() {
        candidateService = new CandidateService(candidateRepository, voterRepository, new CandidateMapper());
    }

    @Test
    void registerCandidate_success_startsWithZeroVotes() {
        CreateCandidateRequest request = new CreateCandidateRequest(" Laura Díaz ", " Partido Verde ");
        when(voterRepository.existsByNormalizedName("laura diaz")).thenReturn(false);
        when(candidateRepository.save(any(Candidate.class))).thenAnswer(inv -> {
            Candidate c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        CandidateResponse response = candidateService.registerCandidate(request);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Laura Díaz");
        assertThat(response.party()).isEqualTo("Partido Verde");
        assertThat(response.votes()).isZero();
    }

    @Test
    void registerCandidate_alreadyVoter_throwsConflict() {
        CreateCandidateRequest request = new CreateCandidateRequest("Ana Pérez", null);
        when(voterRepository.existsByNormalizedName("ana perez")).thenReturn(true);

        assertThatThrownBy(() -> candidateService.registerCandidate(request))
                .isInstanceOf(ConflictException.class);

        verify(candidateRepository, never()).save(any());
    }

    @Test
    void deleteCandidate_withVotes_throwsConflict() {
        Candidate candidate = new Candidate("Laura Díaz", "Verde");
        candidate.setId(10L);
        candidate.setVotes(3L);
        when(candidateRepository.findById(10L)).thenReturn(Optional.of(candidate));

        assertThatThrownBy(() -> candidateService.deleteCandidate(10L))
                .isInstanceOf(ConflictException.class);

        verify(candidateRepository, never()).delete(any());
    }

    @Test
    void deleteCandidate_zeroVotes_deletesSuccessfully() {
        Candidate candidate = new Candidate("Laura Díaz", "Verde");
        candidate.setId(10L);
        candidate.setVotes(0L);
        when(candidateRepository.findById(10L)).thenReturn(Optional.of(candidate));

        candidateService.deleteCandidate(10L);

        verify(candidateRepository).delete(candidate);
    }
}
