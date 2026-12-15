package com.voting.api.controller;

import com.voting.api.dto.CastVoteRequest;
import com.voting.api.dto.VoteResponse;
import com.voting.api.dto.VotingStatisticsResponse;
import com.voting.api.service.VoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/votes")
@Tag(name = "Votes", description = "Vote casting and election statistics")
public class VoteController {

    private final VoteService voteService;

    public VoteController(VoteService voteService) {
        this.voteService = voteService;
    }

    @PostMapping
    @Operation(summary = "Cast a vote (one vote per voter)")
    public ResponseEntity<VoteResponse> castVote(@Valid @RequestBody CastVoteRequest request) {
        VoteResponse created = voteService.castVote(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List all cast votes")
    public ResponseEntity<List<VoteResponse>> getAllVotes() {
        return ResponseEntity.ok(voteService.getAllVotes());
    }

    @GetMapping("/statistics")
    @Operation(summary = "Get voting statistics ordered by votes descending")
    public ResponseEntity<VotingStatisticsResponse> getStatistics() {
        return ResponseEntity.ok(voteService.getStatistics());
    }
}
