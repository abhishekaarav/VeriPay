CREATE EXTENSION IF NOT EXISTS vector WITH SCHEMA public;

CREATE TABLE genai.policy_chunks (
    topic varchar(40) PRIMARY KEY,
    english text NOT NULL,
    hinglish text NOT NULL,
    embedding public.vector(256) NOT NULL
);
