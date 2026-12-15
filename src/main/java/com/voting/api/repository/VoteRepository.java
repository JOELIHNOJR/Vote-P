package com.voting.api.repository;

import com.voting.api.entity.Vote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface VoteRepository extends JpaRepository<Vote, Long> {

    @Query("SELECT v FROM Vote v JOIN FETCH v.voter JOIN FETCH v.candidate ORDER BY v.id ASC")
    List<Vote> findAllWithRelations();
}
