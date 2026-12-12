FROM python:3.11-slim

WORKDIR /app

# Dépendances Python
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# Code applicatif
COPY app ./app

# Valeurs par défaut prêtes pour un lancement direct depuis Docker Desktop (Optional settings -> Host port: 8087)
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    SERVER_HOST=0.0.0.0 \
    SERVER_PORT=8087 \
    DB_HOST=host.docker.internal \
    DB_PORT=5434 \
    DB_NAME=logistique_db \
    DB_USER=postgres \
    DB_PASSWORD=postgres \
    EUREKA_ENABLED=true \
    EUREKA_HOST=host.docker.internal \
    EUREKA_PORT=8761 \
    EUREKA_INSTANCE_IP_ADDRESS=host.docker.internal \
    EVENEMENTS_SERVICE_URL=http://host.docker.internal:8081 \
    RABBITMQ_ENABLED=true \
    RABBITMQ_HOST=host.docker.internal \
    RABBITMQ_PORT=5672 \
    RABBITMQ_USER=guest \
    RABBITMQ_PASS=guest \
    RABBITMQ_EXCHANGE=evenements.topic

EXPOSE 8087

CMD ["sh", "-c", "uvicorn app.main:app --host ${SERVER_HOST:-0.0.0.0} --port ${SERVER_PORT:-8087}"]
