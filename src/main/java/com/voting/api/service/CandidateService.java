package com.voting.api.service;

import com.voting.api.dto.CandidateResponse;
import com.voting.api.dto.CreateCandidateRequest;
import com.voting.api.entity.Candidate;
import com.voting.api.exception.ConflictException;
import com.voting.api.exception.ResourceNotFoundException;
import com.voting.api.mapper.CandidateMapper;
import com.voting.api.repository.CandidateRepository;
import com.voting.api.repository.VoterRepository;
import com.voting.api.util.NormalizationUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CandidateService {

    private final CandidateRepository candidateRepository;
    private final VoterRepository voterRepository;
    private final CandidateMapper candidateMapper;

    public CandidateService(
            CandidateRepository candidateRepository,
            VoterRepository voterRepository,
            CandidateMapper candidateMapper
    ) {
        this.candidateRepository = candidateRepository;
        this.voterRepository = voterRepository;
        this.candidateMapper = candidateMapper;
    }

    @Transactional
    public CandidateResponse registerCandidate(CreateCandidateRequest request) {
        String cleanName = request.name().trim();
        String normalizedName = NormalizationUtils.normalizeName(cleanName);

        if (voterRepository.existsByNormalizedName(normalizedName)) {
            throw new ConflictException("Person '" + cleanName + "' is already registered as a voter");
        }

        String cleanParty = (request.party() == null || request.party().isBlank())
                ? null
                : request.party().trim();

        Candidate candidate = new Candidate(cleanName, cleanParty);
        Candidate saved = candidateRepository.save(candidate);
        return candidateMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CandidateResponse> getAllCandidates() {
        return candidateRepository.findAll().stream()
                .map(candidateMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CandidateResponse getCandidateById(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + id));
        return candidateMapper.toResponse(candidate);
    }

    @Transactional
    public void deleteCandidate(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate not found with id: " + id));

        if (candidate.getVotes() > 0) {
            throw new ConflictException("Cannot delete candidate with id " + id + " because they have already received votes");
        }

        candidateRepository.delete(candidate);
    }
}
