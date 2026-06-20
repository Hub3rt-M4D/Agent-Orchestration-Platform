# rag-service

Standalone, on-premise Retrieval-Augmented Generation service for the Advanced Orchestration Platform.

Built with FastAPI · MongoDB Atlas Vector Search / pgvector · Ollama · LangChain. Pluggable storage backend, attribute-based multi-tenancy, multi-format ingestion (PDF, DOCX, XLSX, TXT, MD, HTML). Runs on-prem or against a managed cluster — zero external LLM API dependencies, zero per-token costs.

---

## v2 capabilities at a glance

| Capability | What |
|---|---|
| **Pluggable storage** | Same code on Postgres+pgvector or MongoDB Atlas. Switch with one env var (`STORAGE_BACKEND`). |
| **Multi-tenancy via data scoping** | Every chunk carries `(office, department, classification, groups)`. Retrieval pre-filters at the index level (Postgres WHERE / Mongo `$vectorSearch.filter`). Viewer identity arrives via `X-User-*` headers from the gateway. |
| **Multi-format ingestion** | Magic-byte detection (not extension-based) with explicit allowlist. Every parser emits canonical Markdown; chunker preserves heading hierarchy in `chunk.extra.headings`. |
| **Multilingual** | `bge-m3` 1024-d embeddings; Spanish + English in the same query and the same corpus. |

---

## Quickstart

Three startup paths depending on which storage backend you want:

```bash
cd rag-service

# (A) Dev: local Postgres+pgvector (default). Everything self-contained.
make up-pg
make pull-models     # one-time, ~6GB: bge-m3 (1GB) + llama3.1:8b (5GB)
make migrate         # apply Alembic 0001 + 0002 + 0003
make demo            # upload a sample document and ask a few questions

# (B) Dev: local MongoDB with Atlas Vector Search support.
make up-mongo-local
make pull-models
# Apply the vector search index (once per cluster):
#   atlas clusters search indexes create --clusterName <name> --file vector-index.json

# (C) Production / Banorte path: MongoDB Atlas in the cloud.
# Set MONGODB_URI in .env first (see .env.example), then:
make up-mongo-atlas
make pull-models
# Apply the vector search index against the Atlas cluster (once).
```

Service URLs after any of the above:

| Component | URL |
|---|---|
| API | http://localhost:8410 |
| Swagger UI (interactive docs) | http://localhost:8410/docs |
| Postgres (pgvector, when active) | localhost:5433 |
| MongoDB (local mongodb-atlas-local, when active) | mongodb://localhost:27017 |
| Ollama (embeddings + LLM) | http://localhost:11434 |

`make help` lists every target.

### Storage backend selection

`STORAGE_BACKEND` controls which storage adapter is loaded at startup:

| Value | Backend | Index management |
|---|---|---|
| `pgvector` (default) | Postgres + pgvector HNSW | Alembic migrations |
| `mongodb` | MongoDB Atlas (cloud or local) | `vector-index.json` applied via `atlas clusters search indexes` |

The `Storage` / `DocumentStore` / `ChunkStore` / `EmbeddingCacheStore` protocols in `storage/base.py` define the contract both backends satisfy. The same FastAPI endpoints, application services, and embedding/LLM providers work identically on either path.

### Multi-tenancy contract

All retrieval endpoints (`POST /v1/retrieve`, `POST /v1/ask`) require viewer-identity headers populated by the upstream gateway:

| Header | Required | Example |
|---|---|---|
| `X-User-Office` | yes | `monterrey-hq` |
| `X-User-Department` | yes | `credit` |
| `X-User-Max-Classification` | yes | `public` / `internal` / `confidential` / `restricted` |
| `X-User-Groups` | no | `fraud-team,credit-leadership` (comma-separated) |

Document uploads (`POST /v1/documents`, `POST /v1/documents/json`) require a `scope` object in the metadata (multipart) or top-level payload (JSON) — there is no default scope; missing or invalid scope returns `422`.

rag-service trusts the headers; it does **not** validate JWTs. Authentication and coarse RBAC are the gateway's responsibility (see `api/scope.py` for the parsing).

---

## Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│  rag-service/  — standalone, single docker-compose.yml            │
│                                                                   │
│   ┌──────────────────────────────────────────────────────────┐   │
│   │  FastAPI (Python 3.13, Uvicorn)                          │   │
│   │    POST /v1/documents       upload (multipart)           │   │
│   │    POST /v1/documents/json  upload (JSON + base64)       │   │
│   │    GET  /v1/documents/{id}  ingestion status             │   │
│   │    GET  /v1/documents       paginated list               │   │
│   │    DELETE /v1/documents/{id}                             │   │
│   │    POST /v1/retrieve        query → top-K chunks         │   │
│   │    POST /v1/ask             query → retrieve + LLM       │   │
│   │    /health  /version  /docs (Swagger UI)                 │   │
│   └─────────┬───────────────────────────────────┬────────────┘   │
│             │                                   │                │
│   ┌─────────▼──────────┐               ┌────────▼──────────┐    │
│   │ ingestion pipeline │               │ retrieval pipeline│    │
│   │  PyPDF parse       │               │ embed query       │    │
│   │  LangChain split   │               │ pgvector search   │    │
│   │  embed (batched)   │               │ token-budget cap  │    │
│   │  SHA-256 cache     │               │ format prompt     │    │
│   │  upsert chunks     │               │ LLM call (ask)    │    │
│   └─────────┬──────────┘               └────────┬──────────┘    │
│             │                                   │                │
│             ▼                                   ▼                │
│   ┌────────────────────┐           ┌────────────────────┐       │
│   │ pgvector :5432     │           │ ollama :11434      │       │
│   │  documents (bytea) │           │  bge-m3 (embed)    │       │
│   │  chunks (vector)   │           │  llama3.1:8b (LLM) │       │
│   │  embedding_cache   │           │  named volume for  │       │
│   │                    │           │  model weights     │       │
│   └────────────────────┘           └────────────────────┘       │
└──────────────────────────────────────────────────────────────────┘
```

### Why this architecture

- **Three small containers, one network, one folder.** Easy to start, stop, hand to ops as a single artefact (`docker compose up -d`).
- **Postgres + pgvector instead of a dedicated vector DB.** One backup story, one engine the team already knows, ACID consistency between document bytes and chunk embeddings (no orphaned vectors). When scale demands it, migration to managed Postgres or a dedicated vector DB is a contained change.
- **Ollama on-prem for both embeddings and the answer LLM.** Zero per-token API cost, zero data egress, fits regulated environments (banks, hospitals, government). Compute trade is addressed in the scalability roadmap below.
- **Model-agnostic via env var.** `EMBEDDING_MODEL=bge-m3`, `LLM_MODEL=llama3.1:8b` today. Swap to `qwen2.5:7b`, `mxbai-embed-large`, or any Ollama-compatible model by changing one line. Provider abstractions also let future commits plug in Gemini / OpenAI / Anthropic without rewriting call sites.
- **Standalone today, integration-ready tomorrow.** No code in this sprint reaches into the Java side. When the security team starts integration, they add JWT middleware + an additive `scope` JSONB column. See the integration roadmap below for details.

---

## API reference

### `POST /v1/documents` — multipart upload

```bash
curl -X POST -F "file=@policy.pdf" -F 'metadata={"source":"intranet"}' \
  http://localhost:8410/v1/documents
```

Returns `202` with `{"document_id": "...", "status": "queued"}`. The actual parsing, splitting, embedding, and persistence happen asynchronously in the background.

### `POST /v1/documents/json` — JSON variant

For non-browser callers (workflow nodes, webhooks):

```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{"filename":"policy.pdf","content_base64":"<base64-bytes>","content_type":"application/pdf"}' \
  http://localhost:8410/v1/documents/json
```

### `GET /v1/documents/{id}` — ingestion status

```json
{
  "id": "...",
  "status": "ready",
  "filename": "policy.pdf",
  "chunks_count": 12,
  "error_message": null
}
```

`status` is one of `queued`, `processing`, `ready`, `failed`.

### `POST /v1/retrieve` — semantic search only

```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{"query":"transfer limits","top_k":5,"similarity_threshold":0.5}' \
  http://localhost:8410/v1/retrieve
```

Returns the top-K chunks ranked by cosine similarity, capped by `max_context_tokens`. Useful when an external system wants raw context to feed to its own LLM.

### `POST /v1/ask` — full RAG loop

```bash
curl -X POST -H "Content-Type: application/json" \
  -d '{"query":"What are the daily transfer limits?"}' \
  http://localhost:8410/v1/ask
```

Returns the LLM-generated answer with citations and a full `token_usage` breakdown (embedding + prompt + response). All optional knobs (top_k, similarity_threshold, max_context_tokens, max_response_tokens, temperature) can be overridden per request.

### `GET /v1/documents` — paginated list

```bash
curl "http://localhost:8410/v1/documents?limit=20&offset=0"
```

### `DELETE /v1/documents/{id}` — cascade delete

Removes the document and all its chunks (FK cascade).

Full interactive API explorer at http://localhost:8410/docs once the stack is up.

---

## Configuration

Every knob is driven by an environment variable. Defaults match `docker-compose.yml`, so the stack runs without a `.env` file.

| Variable | Default | What it does |
|---|---|---|
| **Embeddings** | | |
| `EMBEDDING_PROVIDER` | `ollama` | Currently only `ollama`; abstraction in place for adding more |
| `EMBEDDING_MODEL` | `bge-m3` | Multilingual; covers Spanish + English equally well |
| `EMBEDDING_DIMENSIONS` | `1024` | Must match the model's output dimension |
| `EMBEDDING_BATCH_SIZE` | `32` | Texts per Ollama HTTP call during ingestion |
| **LLM (for /v1/ask)** | | |
| `LLM_PROVIDER` | `ollama` | Currently only `ollama` |
| `LLM_MODEL` | `llama3.1:8b` | Anything Ollama can serve works |
| `LLM_TEMPERATURE` | `0.2` | Lower = more deterministic |
| `LLM_MAX_RESPONSE_TOKENS` | `512` | Upper bound on the answer length |
| **Chunking** | | |
| `CHUNK_SIZE` | `800` | Characters per chunk (LangChain `RecursiveCharacterTextSplitter`) |
| `CHUNK_OVERLAP` | `100` | Character overlap between adjacent chunks |
| **Retrieval** | | |
| `DEFAULT_TOP_K` | `5` | Maximum chunks per query |
| `DEFAULT_SIMILARITY_THRESHOLD` | `0.6` | Cosine similarity floor; tune down if recall is too aggressive |
| `MAX_CONTEXT_TOKENS` | `2000` | Token budget for retrieval context fed to the LLM |
| **Storage backend** | | |
| `STORAGE_BACKEND` | `pgvector` | `pgvector` or `mongodb` |
| `MONGODB_URI` | _(empty)_ | Required when `STORAGE_BACKEND=mongodb`. `mongodb+srv://…` for Atlas, `mongodb://…` for the local container |
| `MONGODB_DATABASE` | `rag_db` | Database name on the Mongo cluster |
| `MONGODB_VECTOR_INDEX` | `chunks_vector_idx` | Atlas Search vector index name (see `vector-index.json`) |
| **Infrastructure** | | |
| `RAG_SERVICE_PORT` | `8410` | Host port the API binds to |
| `OLLAMA_HOST` | `http://ollama:11434` | Internal Docker DNS for in-network Ollama; `http://localhost:11434` when running uvicorn directly on the host |
| `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USER` / `DB_PASSWORD` | postgres / 5432 / rag_db / rag / rag | Postgres connection (pgvector backend) |
| `EUREKA_URL` | _(empty)_ | Optional Spring Cloud registry URL; empty = skip registration (standalone runs) |

Stakeholders can experiment with retrieval/answer quality entirely through the `.env` file — no code changes required.

---

## Token-efficiency mechanisms

Cost matters when the LLM is GPU-served at scale. This sprint ships four mechanisms to keep token spend low; more sit in the scalability roadmap.

| Mechanism | What it saves |
|---|---|
| **SHA-256 embedding cache** (`embedding_cache` table) | Identical chunk text is embedded exactly once, ever. Saves repeated compute on boilerplate, reused passages, re-uploaded versions. |
| **Batched embedding calls** | One Ollama HTTP request per `EMBEDDING_BATCH_SIZE` chunks rather than one per chunk. Reduces network overhead and lets the GPU process batches efficiently. |
| **Token-budget retrieval** | `/v1/retrieve` and `/v1/ask` return chunks in similarity order until either `top_k` is reached or `max_context_tokens` is exhausted. Prevents oversize prompts. |
| **Configurable similarity threshold** | Drop chunks below the threshold so irrelevant context never reaches the LLM. Tunable per request. |

---

## Scalability roadmap

### Phase 1 — this sprint (small)
Single rag-service container, single pgvector, single ollama. HNSW index. BackgroundTasks for ingestion. Suitable for **<1K docs, <100K chunks**, single team.

### Phase 2 — medium scale (10K-100K docs, ~1M chunks)
- Multiple rag-service replicas behind a load balancer (FastAPI is stateless except for in-memory ingestion job state — move to Postgres or Redis).
- Redis + RQ for ingestion queue (replace `BackgroundTasks`).
- Postgres read replicas for retrieval traffic.
- Ollama on a dedicated GPU host.
- Add reranker stage (cross-encoder, top-20 → top-3) and semantic response cache for repeat queries.

### Phase 3 — enterprise (1M+ docs, 100M+ chunks)
- pgvector → managed Postgres (RDS, Cloud SQL, Aurora) OR dedicated vector DB (Qdrant, Weaviate) if benchmarks require it.
- Ollama → vLLM or TGI for higher-throughput LLM serving.
- Split rag-service into `rag-api` and `rag-ingestion-worker` for independent scaling.
- Full observability stack (Prometheus + Grafana + Loki).
- Multi-tenancy via the `scope` JSONB column added by the security integration sprint (see below).

### Phase 4 — bank / regulated on-premise
- Air-gapped Kubernetes deployment, no public internet egress.
- Cluster-local model serving (vLLM on dedicated GPU nodes inside the bank perimeter).
- mTLS between services; KMS-backed encryption at rest.
- Audit logs streamed to the bank SIEM (Splunk, Elastic).
- Disaster recovery: pg_dump backups + Ollama volume snapshots.

---

## Integration roadmap (for the security team's later sprint)

When integration with the main platform begins, the security team will:

1. **Add the `scope` JSONB column** to `documents` and `chunks` via an additive Alembic migration. Existing rows default to `'{}'::jsonb`. Zero downtime.
2. **Add JWT validation middleware** in `rag_service.api.middleware.auth`. Reads `Authorization: Bearer <token>`, validates against `auth-service`'s public key, attaches `request.state.scope` to the request.
3. **Wire scope filtering** into the retrieval queries: when `request.state.scope` is present, AND-filter `chunks.scope @> request.state.scope`. When absent (dev mode), skip the filter.
4. **On the Java side**: add `execution-service/.../proxy/RagServiceProxy.java` (Feign client) and `execution-service/.../runtime/executor/RemoteRagExecutor.java` (`@Component implements RagExecutor`). Mirror the existing `RemoteSandboxExecutor` + `CodeExecutionProxy` pattern line for line. Add `--rag-service.url=http://rag-service:8410` to the platform's `compose.yaml` execution-service block.

The schema and API shapes shipped in this sprint are deliberately integration-friendly so the security team isn't fighting them later.

---

## Out of scope this sprint (deferred to v2)

- All security: JWT validation, RBAC, scope/tenant/department fields, audit log, encryption-at-rest documentation, rate limiting, API keys.
- Java integration on the Spring side.
- Reranker stage, semantic response cache, hybrid retrieval (BM25 + dense), query rewriting.
- CI workflow (`.github/workflows/rag-service.yml`).
- Multiple LLM/embedding providers (Gemini, OpenAI). Abstractions in place; only Ollama is wired.
- Document versioning. Replace semantics for now.
- pgadmin in compose. Use `make shell-db` for inspection.

---

## Development

### Tests

```bash
uv run pytest             # full suite (~42 tests, includes live Ollama integration)
uv run ruff check .       # lint
```

### Migrations

```bash
make migrate                                  # apply pending migrations inside the container
DB_HOST=localhost DB_PORT=5433 \
  uv run alembic upgrade head                  # apply from the host (useful during dev)
DB_HOST=localhost DB_PORT=5433 \
  uv run alembic revision -m "description"     # create a new migration
```

### Inspecting the database

```bash
make shell-db
\dt                       # list tables
\d chunks                 # confirm vector(1024) column + HNSW index
SELECT count(*) FROM documents;
SELECT count(*) FROM chunks;
SELECT count(*) FROM embedding_cache;
```

### Inspecting Ollama

```bash
make shell-rag            # shell into the rag-service container
docker exec rag-ollama ollama list      # which models are pulled
docker exec rag-ollama ollama ps        # which models are loaded in memory
```

### Running the demo

```bash
make demo                                # uses demo/sample.txt + demo/queries.json
./demo/run.sh path/to/your/document.pdf  # custom sample
RAG_URL=http://other-host:8410 ./demo/run.sh   # remote service
```
