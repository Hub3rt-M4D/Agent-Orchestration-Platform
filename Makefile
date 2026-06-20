.DEFAULT_GOAL := help
.PHONY: help \
        up down restart build logs ps clean \
        up-infra up-obs up-services \
        build-all build-spring build-python \
        logs-% build-% restart-% deploy-% \
        db-shell

# Spring Boot services — built with: mvn spring-boot:build-image
SPRING_SERVICES := spring-cloud-config-server naming-server \
                   auth-service workflow-service compile-service execution-service \
                   admin-service audit-service tools-execution-service \
                   authorization-service vault-service mcp-registry-service ai-firewall api-gateway

# Python services — built with: docker compose build
PYTHON_SERVICES := sandbox-lifecicle-service rag-service

# All compose microservices (for selective startup)
SERVICES := $(SPRING_SERVICES) $(PYTHON_SERVICES)

OBS      := prometheus grafana loki promtail alertmanager tempo

# ── Help ──────────────────────────────────────────────────────────────────────
help:
	@printf "\nAdvanced Orchestration Platform\n\n"
	@printf "  \033[1mFull stack\033[0m\n"
	@printf "    make up              Start everything\n"
	@printf "    make down            Stop everything\n"
	@printf "    make restart         Restart everything\n"
	@printf "    make build           Rebuild Python/Dockerfile images (docker compose build)\n"
	@printf "    make logs            Tail all logs\n"
	@printf "    make ps              Show running containers\n"
	@printf "    make clean           Stop + wipe volumes  ⚠\n"
	@printf "\n  \033[1mBuild images\033[0m\n"
	@printf "    make build-all       Build ALL images (Spring via Maven + Python via Docker)\n"
	@printf "    make build-spring    Build all Spring Boot images (mvn spring-boot:build-image)\n"
	@printf "    make build-python    Build Python service images (docker compose build)\n"
	@printf "\n  \033[1mSelective startup\033[0m\n"
	@printf "    make up-infra        Postgres + Config Server only\n"
	@printf "    make up-obs          Observability stack only\n"
	@printf "    make up-services     All microservices (needs infra up)\n"
	@printf "\n  \033[1mPer-service\033[0m  (replace <svc> with the service name)\n"
	@printf "    make logs-<svc>      Tail logs for one service\n"
	@printf "    make build-<svc>     Rebuild image for one service\n"
	@printf "    make restart-<svc>   Restart one service\n"
	@printf "    make deploy-<svc>    Recreate one service with the current image\n"
	@printf "\n  \033[1mDatabase\033[0m\n"
	@printf "    make db-shell        Open psql inside the Postgres container\n"
	@printf "\n  \033[1mSpring services\033[0m\n"
	@printf "    $(SPRING_SERVICES)\n"
	@printf "\n  \033[1mPython services\033[0m\n"
	@printf "    $(PYTHON_SERVICES)\n\n"

# ── Full stack ─────────────────────────────────────────────────────────────────
up:
	docker compose up -d

down:
	docker compose down

restart:
	docker compose restart

build:
	docker compose build

logs:
	docker compose logs -f

ps:
	docker compose ps

clean:
	@printf "\033[33mThis will delete all volumes. Continue? [y/N] \033[0m" && read ans && [ "$$ans" = "y" ]
	docker compose down -v

# ── Build images ───────────────────────────────────────────────────────────────
build-all: build-spring build-python

build-spring:
	@for svc in $(SPRING_SERVICES); do \
	  printf "\033[1m==> Building $$svc\033[0m\n"; \
	  (cd $$svc && mvn spring-boot:build-image -q) || exit 1; \
	done

build-python:
	docker compose build $(PYTHON_SERVICES)

# ── Selective startup ──────────────────────────────────────────────────────────
up-infra:
	docker compose up -d postgres spring-cloud-config-server

up-obs:
	docker compose up -d $(OBS)

up-services:
	docker compose up -d $(SERVICES)

# ── Per-service targets ────────────────────────────────────────────────────────
logs-%:
	docker compose logs -f $*

build-%:
	./scripts/build-images.sh -s $*

restart-%:
	docker compose restart $*

deploy-%:
	docker compose up -d --force-recreate $*

# ── Database ───────────────────────────────────────────────────────────────────
db-shell:
	docker compose exec postgres psql -U $${DB_USER:-flabs}
