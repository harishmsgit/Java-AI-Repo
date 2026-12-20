-- Local only: least-privilege app user (on AWS this is done once by the DBA step in the execution plan).
CREATE USER rpsp_app WITH PASSWORD 'local-only-password';
