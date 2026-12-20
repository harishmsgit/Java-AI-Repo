-- RPSP-SQL: database for rpsp-plan-domain-service.
-- On AWS RDS for PostgreSQL 16, pgvector is available as the "vector" extension.
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS hstore;
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
