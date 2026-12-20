-- The app connects as a least-privilege user. Flyway runs as the owner/admin user.
-- ${app_user} is a Flyway placeholder (FLYWAY_PLACEHOLDERS_APP_USER), the password is set outside Flyway.
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO ${app_user};
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO ${app_user};
