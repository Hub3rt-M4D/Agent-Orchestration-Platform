FROM python:3.12-slim

ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1

WORKDIR /app

# Dependencies are managed at repository root.
COPY requirements.txt /tmp/requirements.txt
RUN pip install --no-cache-dir --upgrade pip && \
    pip install --no-cache-dir -r /tmp/requirements.txt

COPY sandbox-lifecicle-service/ /app/
RUN chmod +x docker-entrypoint.sh

EXPOSE 8405

ENTRYPOINT ["./docker-entrypoint.sh"]
