from functools import lru_cache

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    """Values come from env vars. On EKS they come from the Kubernetes secret that
    RPPM-External-Secrets syncs from AWS SSM. Nothing secret lives in this repo."""

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    database_url: str = "postgresql+psycopg://rpam_app:local-only-password@localhost:5433/rpam"
    okta_issuer: str = "https://YOUR_OKTA_DOMAIN/oauth2/default"
    okta_audience: str = "api://retirement-plan"
    required_scope: str = "rpam.write"
    auth_disabled: bool = False  # true only for local docker compose


@lru_cache
def get_settings() -> Settings:
    return Settings()
