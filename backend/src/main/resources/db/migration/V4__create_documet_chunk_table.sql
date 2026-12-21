-- Enable pgvector
CREATE EXTENSION IF NOT EXISTS vector;

-- Required for the composite foreign key
ALTER TABLE coding_standard_docs
ADD CONSTRAINT uq_coding_standard_docs_docs_repo
UNIQUE (docs_id, repo_id);

-- Create document_chunk table
CREATE TABLE document_chunk (
    chunk_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    chunk_index INTEGER NOT NULL,
    chunk_text TEXT NOT NULL,

    embeddings VECTOR(512),

    docs_id BIGINT NOT NULL,
    repo_id BIGINT NOT NULL,

    CONSTRAINT fk_document_chunk_docs_repo
        FOREIGN KEY (docs_id, repo_id)
        REFERENCES coding_standard_docs (docs_id, repo_id)
        ON DELETE CASCADE
);

-- Indexes for repository and document filtering
CREATE INDEX idx_document_chunk_repo
ON document_chunk(repo_id);

CREATE INDEX idx_document_chunk_docs
ON document_chunk(docs_id);