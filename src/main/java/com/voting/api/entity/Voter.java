package com.voting.api.entity;

import com.voting.api.util.NormalizationUtils;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "voters")
public class Voter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "normalized_name", nullable = false, length = 120)
    private String normalizedName;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "has_voted", nullable = false)
    private boolean hasVoted = false;

    public Voter() {
    }

    public Voter(String name, String email) {
        this.name = name;
        this.email = email;
        this.hasVoted = false;
        syncNormalizedFields();
    }

    @PrePersist
    @PreUpdate
    private void syncNormalizedFields() {
        this.normalizedName = NormalizationUtils.normalizeName(this.name);
        this.email = NormalizationUtils.normalizeEmail(this.email);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.normalizedName = NormalizationUtils.normalizeName(name);
    }

    public String getNormalizedName() {
        return normalizedName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = NormalizationUtils.normalizeEmail(email);
    }

    public boolean isHasVoted() {
        return hasVoted;
    }

    public void setHasVoted(boolean hasVoted) {
        this.hasVoted = hasVoted;
    }
}
