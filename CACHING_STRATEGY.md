# Caching Strategy — Synapse Microservices Platform

## Executive Summary

The platform currently has two narrow caches: a SHA-256/PostgreSQL embedding cache in the RAG service and an in-process MCP session map. Every other hot path hits PostgreSQL or a downstream service on every request. The strategy below adds **Caffeine** (in-process, bounded LRU) to three Java services and an **L1 in-memory dict** to the RAG Python service, eliminating the most expensive repeated reads with zero new infrastructure.

---

## Bottleneck Map

| Hot Path | Current Behavior | Cost per Execution |
|---|---|---|
| `GET /compile/workflow/{id}` | Feign → workflow-service → 2 DB queries (workflow + nodes) | ~2–10 ms DB + network |
| `GET /execute/workflow/{id}` | Triggers compile → same 2 DB queries | Stacked on top of compile |
| MCP tool discovery | `findAll()` / `findById()` → PostgreSQL on every tool call | ~1–3 ms per tool node |
| RAG embed | SHA-256 lookup → DB round-trip even for seen hashes | ~1–2 ms per chunk |
| Workflow node reads (node by id) | Always hits PostgreSQL | ~1 ms each |

---

## Cache Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                        execution-service                        │
│                         (no cache here)                         │
└────────────────────────┬────────────────────────────────────────┘
                         │ Feign HTTP
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│                        compile-service                          │
│  Cache: compiledWorkflows                                       │
│  Caffeine  maxSize=200  TTL=5 min  key=workflowId              │
└────────────────────────┬────────────────────────────────────────┘
                         │ Feign HTTP
                         ▼
┌─────────────────────────────────────────────────────────────────┐
│                       workflow-service                          │
│  Cache: workflows       maxSize=500  TTL=15 min  key=id         │
│  Cache: nodesByWorkflow maxSize=500  TTL=15 min  key=workflowId │
│  Cache: nodes           maxSize=500  TTL=15 min  key=id         │
│  Eviction: @CacheEvict on every mutation (PUT / DELETE)        │
└────────────────────────┬────────────────────────────────────────┘
                         │ PostgreSQL
                         ▼
                    workflow_db

┌─────────────────────────────────────────────────────────────────┐
│                     mcp-registry-service                        │
│  Cache: mcpServers  maxSize=200  TTL=5 min  (single entry)      │
│  Cache: mcpServer   maxSize=200  TTL=5 min  key=id             │
│  Eviction: @CacheEvict on create / update / updateStatus / del  │
└────────────────────────┬────────────────────────────────────────┘
                         │ PostgreSQL
                         ▼
                   mcp_registry_db

┌─────────────────────────────────────────────────────────────────┐
│                         rag-service                             │
│  L1: in-process LRU dict  maxSize=2048  (module-level singleton)│
│  L2: PostgreSQL embedding_cache table  (SHA-256 keyed)          │
│  Backend: Ollama /api/embed                                     │
└─────────────────────────────────────────────────────────────────┘
```

---

## Service-by-Service Implementation

### 1. workflow-service

**Why**: compile-service calls `GET /workflows/{id}` and `GET /nodes/workflow/{id}` via Feign on every compilation. These are read-heavy, deterministic, and change only when a user edits a workflow.

**Dependencies to add (pom.xml)**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

**Enable caching (WorkflowServiceApplication.java)**
```java
@EnableCaching
@SpringBootApplication
@EnableFeignClients
public class WorkflowServiceApplication { ... }
```

**Cache config (workflow-service.properties)**
```properties
spring.cache.type=caffeine
spring.cache.caffeine.spec=maximumSize=500,expireAfterWrite=15m
spring.cache.cache-names=workflows,nodesByWorkflow,nodes
```

**Annotations — WorkflowService.java**
```java
@Cacheable(value = "workflows", key = "#id")
public Workflow findById(UUID id) { ... }

@CacheEvict(value = {"workflows", "nodesByWorkflow"}, key = "#id")
public Workflow updateWorkflow(UUID id, CreateWorkflowRequest request) { ... }

@CacheEvict(value = {"workflows", "nodesByWorkflow"}, key = "#id")
public void deleteWorkflow(UUID id) { ... }
```

**Annotations — NodeService.java**
```java
@Cacheable(value = "nodes", key = "#id")
public Node findById(UUID id) { ... }

@Cacheable(value = "nodesByWorkflow", key = "#workflowId")
public List<Node> getNodesByWorkflowId(UUID workflowId) { ... }

// create / update / delete evict all nodesByWorkflow entries
// because we don't always know the workflowId at eviction time
@CacheEvict(value = {"nodes", "nodesByWorkflow"}, allEntries = true)
public Node createNode(CreateNodeRequest request) { ... }

@Caching(evict = {
    @CacheEvict(value = "nodes", key = "#id"),
    @CacheEvict(value = "nodesByWorkflow", allEntries = true)
})
public Node updateNode(UUID id, CreateNodeRequest request) { ... }

@Caching(evict = {
    @CacheEvict(value = "nodes", key = "#id"),
    @CacheEvict(value = "nodesByWorkflow", allEntries = true)
})
public void deleteNode(UUID id) { ... }
```

**Expected impact**: Eliminates 2 DB queries per workflow execution for already-seen workflows. With a 15-minute TTL the cache survives many execution runs between edits.

---

### 2. compile-service

**Why**: `WorkflowCompiler.compile()` is called by execution-service on every workflow run. The output is deterministic for a given workflow version (the service already computes a `sourceHash`). Re-compiling the same workflow repeatedly wastes CPU and network.

**Dependencies to add (pom.xml)**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

**Enable caching (CompileServiceApplication.java)**
```java
@EnableCaching
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableFeignClients
public class CompileServiceApplication { ... }
```

**Cache config (compile-service.properties)**
```properties
spring.cache.type=caffeine
spring.cache.caffeine.spec=maximumSize=200,expireAfterWrite=5m
spring.cache.cache-names=compiledWorkflows
```

**Annotation — WorkflowCompiler.java**
```java
@Cacheable(value = "compiledWorkflows", key = "#workflowId")
public CompiledWorkflow compile(UUID workflowId) { ... }
```

**TTL rationale**: 5 minutes is short enough that a workflow edit propagates quickly to execution runs, while long enough to absorb burst traffic against the same workflow (e.g., concurrent executions or frequent polling).

**Expected impact**: After the first compile, every subsequent execution of the same workflow is served from memory in microseconds instead of ~10–50 ms of Feign + DB work.

---

### 3. mcp-registry-service

**Why**: `McpServerService.findAll()` is called during tool-node execution to discover registered MCP servers. The server list changes only when an admin registers or removes a server, but it is read on every AI node execution that uses tools.

**Dependencies to add (pom.xml)**
```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-cache</artifactId>
</dependency>
<dependency>
    <groupId>com.github.ben-manes.caffeine</groupId>
    <artifactId>caffeine</artifactId>
</dependency>
```

**Enable caching (McpRegistryServiceApplication.java)**
```java
@EnableCaching
@SpringBootApplication
@EnableFeignClients
public class McpRegistryServiceApplication { ... }
```

**Cache config (mcp-registry-service.properties)**
```properties
spring.cache.type=caffeine
spring.cache.caffeine.spec=maximumSize=200,expireAfterWrite=5m
spring.cache.cache-names=mcpServers,mcpServer
```

**Annotations — McpServerService.java**
```java
@Cacheable("mcpServers")
public List<McpServerResponse> findAll() { ... }

@Cacheable(value = "mcpServer", key = "#id")
public McpServerResponse findById(UUID id) { ... }

@CacheEvict(value = {"mcpServers", "mcpServer"}, allEntries = true)
public McpServerResponse create(McpServerRequest request) { ... }

@CacheEvict(value = {"mcpServers", "mcpServer"}, allEntries = true)
public McpServerResponse update(UUID id, McpServerRequest request) { ... }

@CacheEvict(value = {"mcpServers", "mcpServer"}, allEntries = true)
public McpServerResponse updateStatus(UUID id, McpServerStatusRequest request) { ... }

@CacheEvict(value = {"mcpServers", "mcpServer"}, allEntries = true)
public void delete(UUID id) { ... }
```

**Expected impact**: Eliminates a PostgreSQL query on every tool-using AI node execution. With few MCP servers registered, cache hit rate will be near 100%.

---

### 4. rag-service (Python)

**Why**: `CachedEmbeddingProvider` already avoids re-calling Ollama for seen text hashes, but it pays a PostgreSQL round-trip (`get_many`) for every batch even when the hashes were seen in a recent request. An in-process LRU dict eliminates that DB hit for the hot set.

**Current flow**
```
embed(texts) → SHA-256 hashes → DB get_many → Ollama (misses only) → DB put_many
```

**New flow**
```
embed(texts) → SHA-256 hashes → L1 LRU dict (microseconds)
                                    ↓ misses only
                               DB get_many
                                    ↓ misses only
                               Ollama
                                    ↓ populate both L1 and DB
```

**Changes — embeddings/cache.py**

Add `_L1Cache` class and wire it into `CachedEmbeddingProvider`:

```python
from collections import OrderedDict

class _L1Cache:
    """Bounded in-process LRU cache for embedding vectors."""

    def __init__(self, maxsize: int = 2048) -> None:
        self._data: OrderedDict[str, list[float]] = OrderedDict()
        self._maxsize = maxsize

    def get_many(self, hashes: list[str]) -> dict[str, list[float]]:
        result = {}
        for h in hashes:
            if h in self._data:
                self._data.move_to_end(h)
                result[h] = self._data[h]
        return result

    def put_many(self, items: dict[str, list[float]]) -> None:
        for h, vec in items.items():
            if h in self._data:
                self._data.move_to_end(h)
            else:
                if len(self._data) >= self._maxsize:
                    self._data.popitem(last=False)
                self._data[h] = vec


class CachedEmbeddingProvider(EmbeddingProvider):
    def __init__(self, *, inner: EmbeddingProvider, cache: EmbeddingCacheStore,
                 l1: _L1Cache | None = None) -> None:
        self._inner = inner
        self._cache = cache
        self._l1 = l1

    async def embed(self, texts: list[str]) -> list[list[float]]:
        if not texts:
            return []

        hashes = [_sha256(t) for t in texts]

        # L1 hit
        l1_hits: dict[str, list[float]] = self._l1.get_many(hashes) if self._l1 else {}

        l1_miss_hashes = [h for h in set(hashes) if h not in l1_hits]
        db_hits: dict[str, list[float]] = {}
        if l1_miss_hashes:
            db_hits = await self._cache.get_many(l1_miss_hashes)
            if self._l1 and db_hits:
                self._l1.put_many(db_hits)

        cached = {**l1_hits, **db_hits}

        seen_hashes: set[str] = set()
        missing_indexes: list[int] = []
        missing_texts: list[str] = []
        for i, (h, t) in enumerate(zip(hashes, texts, strict=True)):
            if h in cached or h in seen_hashes:
                continue
            seen_hashes.add(h)
            missing_indexes.append(i)
            missing_texts.append(t)

        if missing_texts:
            new_vectors = await self._inner.embed(missing_texts)
            new_items = {hashes[idx]: vec for idx, vec in zip(missing_indexes, new_vectors, strict=True)}
            await self._cache.put_many(new_items)
            if self._l1:
                self._l1.put_many(new_items)
            cached.update(new_items)

        return [cached[h] for h in hashes]
```

**Changes — embeddings/factory.py**

Create the L1 cache as a module-level singleton alongside `_inner_provider`:

```python
_l1_cache: _L1Cache = _L1Cache(maxsize=2048)

def get_embedder(cache: EmbeddingCacheStore) -> EmbeddingProvider:
    return CachedEmbeddingProvider(inner=get_inner_provider(), cache=cache, l1=_l1_cache)
```

**Expected impact**: For repeated RAG queries against the same document corpus, the L1 hit rate for re-used chunk hashes will be high. Each L1 hit saves ~1–2 ms of PostgreSQL latency.

---

## Cache Sizing & TTL Rationale

| Cache | maxSize | TTL | Rationale |
|---|---|---|---|
| `workflows` | 500 | 15 min | Workflows are few and change rarely; long TTL amortizes edits |
| `nodesByWorkflow` | 500 | 15 min | Node lists are stable between edits; eviction on mutation keeps it correct |
| `nodes` | 500 | 15 min | Single-node lookups by compile-service |
| `compiledWorkflows` | 200 | 5 min | TTL-based invalidation; 5 min ensures edits propagate within a working session |
| `mcpServers` | 200 | 5 min | MCP server list is admin-managed and nearly static in practice |
| `mcpServer` | 200 | 5 min | Same reasoning, per-server detail |
| L1 embedding LRU | 2048 | unbounded (LRU eviction) | Embeddings are immutable; same text always maps to same vector |

---

## Staleness Windows

| Scenario | Worst-case staleness | Acceptable? |
|---|---|---|
| Workflow node edited, execution runs immediately | Up to 5 min (compile TTL) | Yes — deployments should activate workflows explicitly |
| Workflow deleted, execution attempted | Up to 5 min | Mitigated by workflow status checks in execution-service |
| MCP server removed, tool called | Up to 5 min | Tool call will fail with a connection error, not a silent wrong result |
| Same text re-embedded after process restart | None — L1 cleared, falls through to DB | Correct |

---

## What This Does NOT Cache

| Item | Reason not cached |
|---|---|
| JWT validation results | Short-lived tokens, security-sensitive; Feign calls in gateway are fast |
| Vault secrets (decrypted) | Sensitive data; AES-GCM decryption is fast (~µs); cache risk outweighs gain |
| Workflow execution state | Mutable per-run; H2 in-memory already serves this |
| Auth user credentials | Security-sensitive; BCrypt verify is the bottleneck, not DB lookup |
| AI Firewall responses | Content varies per request; caching would defeat the firewall |
| Audit events | Write-only path |

---

## Observability

Add the following to your Micrometer/Prometheus scrape config to track cache effectiveness:

- `cache.gets{name="compiledWorkflows", result="hit"}` — primary hit rate metric
- `cache.gets{name="workflows", result="miss"}` — should drop after warmup
- `cache.size{name="compiledWorkflows"}` — ensure not approaching maxSize

Spring Boot Actuator exposes cache metrics automatically at `/actuator/metrics/cache.gets` once `spring-boot-starter-cache` is on the classpath.

---

## Migration Path to Distributed Cache (future)

If the platform scales to multiple instances per service, replace Caffeine with Redis:

1. Add `spring-boot-starter-data-redis` + `spring-data-redis` to each service pom.xml
2. Add a Redis container to `compose.yaml`
3. Change `spring.cache.type=caffeine` → `spring.cache.type=redis` in each properties file
4. Add `spring.data.redis.host=redis` + port config
5. All `@Cacheable`/`@CacheEvict` annotations remain unchanged — Spring Cache abstraction handles the switch

The annotation-based approach here was chosen specifically to make this migration a config-only change.
