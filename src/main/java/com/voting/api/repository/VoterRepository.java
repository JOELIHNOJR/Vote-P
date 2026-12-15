package com.voting.api.repository;

import com.voting.api.entity.Voter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VoterRepository extends JpaRepository<Voter, Long> {

    boolean existsByEmail(String email);

    boolean existsByNormalizedName(String normalizedName);

    long countByHasVotedTrue();

    @Modifying(clearAutomatically = true)
    @Query("UPDATE Voter v SET v.hasVoted = true WHERE v.id = :id AND v.hasVoted = false")
    int markAsVotedIfNotVoted(@Param("id") Long id);
}
