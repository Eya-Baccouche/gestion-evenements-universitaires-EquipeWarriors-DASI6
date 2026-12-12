from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", env_file_encoding="utf-8", extra="ignore")

    # Serveur applicatif
    app_name: str = "logistique"
    server_host: str = "0.0.0.0"
    server_port: int = 8087

    # Base de données PostgreSQL (Database-per-Service : logistique_db)
    db_host: str = "localhost"
    db_port: int = 5434
    db_name: str = "logistique_db"
    db_user: str = "postgres"
    db_password: str = "postgres"
    database_url: str | None = None

    # Service Discovery (Eureka)
    eureka_enabled: bool = True
    eureka_host: str = "localhost"
    eureka_port: int = 8761
    eureka_instance_ip_address: str = "127.0.0.1"

    # Communication synchrone vers evenements-service
    evenements_service_name: str = "evenements-service"
    evenements_service_url: str = "http://localhost:8081"
    validate_evenement_strict: bool = False

    # Communication asynchrone (RabbitMQ — même TopicExchange que evenements & sponsors)
    rabbitmq_enabled: bool = True
    rabbitmq_host: str = "localhost"
    rabbitmq_port: int = 5672
    rabbitmq_user: str = "guest"
    rabbitmq_pass: str = "guest"
    rabbitmq_exchange: str = "evenements.topic"

    # Initialisation de données de démonstration si tables vides
    seed_demo_data: bool = True

    @property
    def effective_database_url(self) -> str:
        if self.database_url:
            return self.database_url
        return (
            f"postgresql+psycopg2://{self.db_user}:{self.db_password}"
            f"@{self.db_host}:{self.db_port}/{self.db_name}"
        )

    @property
    def eureka_base_url(self) -> str:
        return f"http://{self.eureka_host}:{self.eureka_port}/eureka"


settings = Settings()
