package com.voting.api.service;

import com.voting.api.dto.CreateVoterRequest;
import com.voting.api.dto.VoterResponse;
import com.voting.api.entity.Voter;
import com.voting.api.exception.ConflictException;
import com.voting.api.exception.ResourceNotFoundException;
import com.voting.api.mapper.VoterMapper;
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
class VoterServiceTest {

    @Mock
    private VoterRepository voterRepository;

    @Mock
    private CandidateRepository candidateRepository;

    private VoterService voterService;

    @BeforeEach
    void setUp() {
        voterService = new VoterService(voterRepository, candidateRepository, new VoterMapper());
    }

    @Test
    void registerVoter_success_normalizesEmailAndDefaultsHasVotedFalse() {
        CreateVoterRequest request = new CreateVoterRequest("  Ana Pérez ", "ANA@Mail.com ");
        when(voterRepository.existsByEmail("ana@mail.com")).thenReturn(false);
        when(candidateRepository.existsByNormalizedName("ana perez")).thenReturn(false);
        when(voterRepository.saveAndFlush(any(Voter.class))).thenAnswer(inv -> {
            Voter v = inv.getArgument(0);
            v.setId(1L);
            return v;
        });

        VoterResponse response = voterService.registerVoter(request);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Ana Pérez");
        assertThat(response.email()).isEqualTo("ana@mail.com");
        assertThat(response.hasVoted()).isFalse();
    }

    @Test
    void registerVoter_duplicateEmail_throwsConflict() {
        CreateVoterRequest request = new CreateVoterRequest("Ana Pérez", "ANA@mail.com");
        when(voterRepository.existsByEmail("ana@mail.com")).thenReturn(true);

        assertThatThrownBy(() -> voterService.registerVoter(request))
                .isInstanceOf(ConflictException.class);

        verify(voterRepository, never()).saveAndFlush(any());
    }

    @Test
    void registerVoter_alreadyCandidate_throwsConflict() {
        CreateVoterRequest request = new CreateVoterRequest("Carlos Gómez", "carlos@mail.com");
        when(voterRepository.existsByEmail("carlos@mail.com")).thenReturn(false);
        when(candidateRepository.existsByNormalizedName("carlos gomez")).thenReturn(true);

        assertThatThrownBy(() -> voterService.registerVoter(request))
                .isInstanceOf(ConflictException.class);

        verify(voterRepository, never()).saveAndFlush(any());
    }

    @Test
    void getVoterById_notFound_throwsResourceNotFound() {
        when(voterRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> voterService.getVoterById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteVoter_alreadyVoted_throwsConflict() {
        Voter voter = new Voter("Ana", "ana@mail.com");
        voter.setId(1L);
        voter.setHasVoted(true);
        when(voterRepository.findById(1L)).thenReturn(Optional.of(voter));

        assertThatThrownBy(() -> voterService.deleteVoter(1L))
                .isInstanceOf(ConflictException.class);

        verify(voterRepository, never()).delete(any());
    }

    @Test
    void deleteVoter_notVoted_deletesSuccessfully() {
        Voter voter = new Voter("Ana", "ana@mail.com");
        voter.setId(1L);
        voter.setHasVoted(false);
        when(voterRepository.findById(1L)).thenReturn(Optional.of(voter));

        voterService.deleteVoter(1L);

        verify(voterRepository).delete(voter);
    }
}
