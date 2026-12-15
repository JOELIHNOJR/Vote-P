package com.voting.api.repository;

import com.voting.api.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CandidateRepository extends JpaRepository<Candidate, Long> {

    boolean existsByNormalizedName(String normalizedName);

    List<Candidate> findAllByOrderByVotesDescIdAsc();

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Candidate c SET c.votes = c.votes + 1 WHERE c.id = :id")
    int incrementVotes(@Param("id") Long id);
}
