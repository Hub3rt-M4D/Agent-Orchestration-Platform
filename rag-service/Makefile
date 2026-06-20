.PHONY: help up up-pg up-mongo-local up-mongo-atlas down clean logs ps migrate test demo pull-models shell-db shell-mongo shell-rag

COMPOSE := docker compose

help: ## Show this help
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-18s\033[0m %s\n", $$1, $$2}'

up: up-pg ## Alias for up-pg (default pgvector backend)

up-pg: ## Start the stack with pgvector backend (postgres + ollama + rag)
	STORAGE_BACKEND=pgvector COMPOSE_PROFILES=pgvector $(COMPOSE) up -d --build
	@echo ""
	@echo "  backend:      pgvector (local postgres)"
	@echo "  rag-service:  http://localhost:$${RAG_SERVICE_PORT:-8410}"
	@echo "  swagger ui:   http://localhost:$${RAG_SERVICE_PORT:-8410}/docs"
	@echo "  postgres:     localhost:$${POSTGRES_HOST_PORT:-5433}"
	@echo "  ollama:       http://localhost:$${OLLAMA_HOST_PORT:-11434}"

up-mongo-local: ## Start the stack with MongoDB backend, local mongodb-atlas-local container
	STORAGE_BACKEND=mongodb \
	MONGODB_URI=mongodb://$${MONGODB_ROOT_USER:-rag}:$${MONGODB_ROOT_PASSWORD:-rag}@mongodb:27017/?authSource=admin \
	COMPOSE_PROFILES=mongodb-local $(COMPOSE) up -d --build
	@echo ""
	@echo "  backend:      mongodb (local mongodb-atlas-local)"
	@echo "  rag-service:  http://localhost:$${RAG_SERVICE_PORT:-8410}"
	@echo "  swagger ui:   http://localhost:$${RAG_SERVICE_PORT:-8410}/docs"
	@echo "  mongodb:      mongodb://localhost:$${MONGODB_HOST_PORT:-27017}"
	@echo "  ollama:       http://localhost:$${OLLAMA_HOST_PORT:-11434}"

up-mongo-atlas: ## Start the stack pointed at Atlas cloud (set MONGODB_URI in .env first)
	@if [ -z "$$MONGODB_URI" ] && ! grep -q '^MONGODB_URI=' .env 2>/dev/null; then \
		echo "ERROR: MONGODB_URI must be set (in .env or environment) for Atlas cloud."; \
		echo "       Example: MONGODB_URI=mongodb+srv://user:pass@cluster.mongodb.net/..."; \
		exit 1; \
	fi
	STORAGE_BACKEND=mongodb $(COMPOSE) up -d --build
	@echo ""
	@echo "  backend:      mongodb (Atlas cloud)"
	@echo "  rag-service:  http://localhost:$${RAG_SERVICE_PORT:-8410}"
	@echo "  swagger ui:   http://localhost:$${RAG_SERVICE_PORT:-8410}/docs"
	@echo "  ollama:       http://localhost:$${OLLAMA_HOST_PORT:-11434}"

down: ## Stop the stack (preserves volumes)
	COMPOSE_PROFILES=pgvector,mongodb-local $(COMPOSE) down

clean: ## Stop the stack and DELETE volumes (loses all DB data + Ollama models)
	COMPOSE_PROFILES=pgvector,mongodb-local $(COMPOSE) down -v

logs: ## Tail logs from all containers
	$(COMPOSE) logs -f

ps: ## Show container status
	$(COMPOSE) ps

pull-models: ## One-time: pull bge-m3 + llama3.1:8b into the ollama container (~6GB)
	@echo "Pulling $${EMBEDDING_MODEL:-bge-m3} (~1GB)..."
	docker exec rag-ollama ollama pull $${EMBEDDING_MODEL:-bge-m3}
	@echo "Pulling $${LLM_MODEL:-llama3.1:8b} (~5GB)..."
	docker exec rag-ollama ollama pull $${LLM_MODEL:-llama3.1:8b}
	@echo "Models cached in the ollama-data volume; no re-pull needed across restarts."

migrate: ## Run alembic migrations against postgres (pgvector backend only)
	@backend=$${STORAGE_BACKEND:-pgvector}; \
	if [ "$$backend" != "pgvector" ]; then \
		echo "migrate: skipping — STORAGE_BACKEND=$$backend has no Alembic migrations"; \
		echo "         (MongoDB indexes are created automatically on app startup)"; \
		exit 0; \
	fi; \
	$(COMPOSE) exec rag-service alembic upgrade head

test: ## Run pytest locally (not inside the container)
	uv run pytest

demo: ## Run end-to-end demo
	@if [ ! -x ./demo/run.sh ]; then echo "demo/run.sh not present"; exit 1; fi
	./demo/run.sh

shell-db: ## Open psql against the rag database (pgvector backend)
	$(COMPOSE) exec postgres psql -U $${DB_USER:-rag} -d $${DB_NAME:-rag_db}

shell-mongo: ## Open mongosh against the local mongodb container
	$(COMPOSE) exec mongodb mongosh -u $${MONGODB_ROOT_USER:-rag} -p $${MONGODB_ROOT_PASSWORD:-rag} --authenticationDatabase admin

shell-rag: ## Open a shell inside the rag-service container
	$(COMPOSE) exec rag-service /bin/bash
