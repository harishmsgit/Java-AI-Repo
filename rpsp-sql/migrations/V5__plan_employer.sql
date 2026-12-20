-- v1.1.0 of the BFF/RPSP contract: each plan belongs to an employer managed in ccm-user-management.
ALTER TABLE plan ADD COLUMN employer_id VARCHAR(10);
CREATE INDEX plan_employer_idx ON plan (employer_id);
