-- 三期：云端 PostgreSQL + pgvector
-- 目标库：tuyun_think_tank_vector（不要在其他项目库执行）
CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE IF NOT EXISTS picture_embedding (
    picture_id BIGINT PRIMARY KEY,
    revision INT NOT NULL,
    source_hash VARCHAR(64) NOT NULL,
    model_version VARCHAR(128) NOT NULL,
    embedding vector(1536) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_picture_embedding_hnsw
    ON picture_embedding USING hnsw (embedding vector_cosine_ops);

CREATE INDEX IF NOT EXISTS idx_picture_embedding_model
    ON picture_embedding (model_version);
