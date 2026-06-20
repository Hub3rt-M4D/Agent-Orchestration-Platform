FROM python:3.13-slim

ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1

WORKDIR /app

COPY pyproject.toml README.md ./
COPY src ./src
COPY static ./static
# Migration assets — required so the container can run `alembic upgrade head`
# on startup (see docker-entrypoint.sh). alembic + asyncpg are runtime deps.
COPY alembic.ini ./
COPY migrations ./migrations
COPY docker-entrypoint.sh ./

RUN pip install --no-cache-dir . \
    && chmod +x docker-entrypoint.sh

EXPOSE 8410

ENTRYPOINT ["./docker-entrypoint.sh"]
