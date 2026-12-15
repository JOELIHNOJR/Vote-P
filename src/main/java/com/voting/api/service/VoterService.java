package com.voting.api.service;

import com.voting.api.dto.CreateVoterRequest;
import com.voting.api.dto.VoterResponse;
import com.voting.api.entity.Voter;
import com.voting.api.exception.ConflictException;
import com.voting.api.exception.ResourceNotFoundException;
import com.voting.api.mapper.VoterMapper;
import com.voting.api.repository.CandidateRepository;
import com.voting.api.repository.VoterRepository;
import com.voting.api.util.NormalizationUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VoterService {

    private final VoterRepository voterRepository;
    private final CandidateRepository candidateRepository;
    private final VoterMapper voterMapper;

    public VoterService(
            VoterRepository voterRepository,
            CandidateRepository candidateRepository,
            VoterMapper voterMapper
    ) {
        this.voterRepository = voterRepository;
        this.candidateRepository = candidateRepository;
        this.voterMapper = voterMapper;
    }

    @Transactional
    public VoterResponse registerVoter(CreateVoterRequest request) {
        String cleanName = request.name().trim();
        String normalizedName = NormalizationUtils.normalizeName(cleanName);
        String normalizedEmail = NormalizationUtils.normalizeEmail(request.email());

        if (voterRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("A voter with email '" + normalizedEmail + "' already exists");
        }
        if (candidateRepository.existsByNormalizedName(normalizedName)) {
            throw new ConflictException("Person '" + cleanName + "' is already registered as a candidate");
        }

        Voter voter = new Voter(cleanName, normalizedEmail);
        try {
            Voter saved = voterRepository.saveAndFlush(voter);
            return voterMapper.toResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("A voter with email '" + normalizedEmail + "' already exists");
        }
    }

    @Transactional(readOnly = true)
    public List<VoterResponse> getAllVoters() {
        return voterRepository.findAll().stream()
                .map(voterMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public VoterResponse getVoterById(Long id) {
        Voter voter = voterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with id: " + id));
        return voterMapper.toResponse(voter);
    }

    @Transactional
    public void deleteVoter(Long id) {
        Voter voter = voterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Voter not found with id: " + id));

        if (voter.isHasVoted()) {
            throw new ConflictException("Cannot delete voter with id " + id + " because they have already voted");
        }

        voterRepository.delete(voter);
    }
}
