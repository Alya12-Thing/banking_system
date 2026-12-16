from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    APP_NAME: str = "ITE 152.1 Bank System API"
    DATABASE_URL: str = "sqlite:///./bank_system.db"

    # PayMongo keys (test/sandbox)
    PAYMONGO_SECRET_KEY: str = ""
    PAYMONGO_WEBHOOK_SECRET: str = ""

    # Didit KYC settings
    DIDIT_API_KEY: str = ""
    DIDIT_WORKFLOW_ID: str = ""
    DIDIT_BASE_URL: str = "https://verification.didit.me"

    model_config = SettingsConfigDict(env_file=".env", extra="ignore")


settings = Settings()