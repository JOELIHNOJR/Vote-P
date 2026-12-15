CREATE TABLE voters (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    normalized_name VARCHAR(120) NOT NULL,
    email           VARCHAR(180) NOT NULL,
    has_voted       BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_voters_email UNIQUE (email)
);

CREATE INDEX idx_voters_normalized_name ON voters (normalized_name);

CREATE TABLE candidates (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(120) NOT NULL,
    normalized_name VARCHAR(120) NOT NULL,
    party           VARCHAR(120),
    votes           BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT chk_candidates_votes_non_negative CHECK (votes >= 0)
);

CREATE INDEX idx_candidates_normalized_name ON candidates (normalized_name);

CREATE TABLE votes (
    id           BIGSERIAL PRIMARY KEY,
    voter_id     BIGINT NOT NULL,
    candidate_id BIGINT NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_votes_voter     FOREIGN KEY (voter_id) REFERENCES voters (id),
    CONSTRAINT fk_votes_candidate FOREIGN KEY (candidate_id) REFERENCES candidates (id),
    CONSTRAINT uk_votes_voter_id  UNIQUE (voter_id)
);

CREATE INDEX idx_votes_candidate_id ON votes (candidate_id);
