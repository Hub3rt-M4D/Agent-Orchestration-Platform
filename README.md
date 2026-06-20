# Synapse — Plataforma de Orquestación de Agentes IA

Plataforma de microservicios para construir, gestionar y ejecutar **flujos de trabajo de agentes de inteligencia artificial** basados en grafos de nodos. Cada flujo de trabajo es un grafo dirigido donde cada nodo representa una operación (llamar a un modelo de IA, ejecutar código, consultar documentos, tomar decisiones, etc.). La plataforma compila ese grafo en un grafo de agentes de **Google ADK** y lo ejecuta en tiempo real.

Todo el tráfico externo entra por un único **API Gateway** que valida JWT y aplica control de acceso por roles (RBAC).

---

## Índice

1. [Arquitectura General](#arquitectura-general)
2. [Mapa de Servicios](#mapa-de-servicios)
3. [Stack Tecnológico](#stack-tecnológico)
4. [Infraestructura](#infraestructura)
5. [Servicios de Negocio (Spring Boot / Java)](#servicios-de-negocio-spring-boot--java)
6. [Servicios Python](#servicios-python)
7. [Servicios MCP](#servicios-mcp)
8. [Seguridad](#seguridad)
9. [API Reference](#api-reference)
10. [Modelo de Datos](#modelo-de-datos)
11. [Flujo de Ejecución](#flujo-de-ejecución)
12. [Primeros Pasos](#primeros-pasos)
13. [Configuración y Variables de Entorno](#configuración-y-variables-de-entorno)
14. [Deploy en GCP & CI/CD](#deploy-en-gcp--cicd)
15. [Bases de Datos](#bases-de-datos)
16. [Observabilidad](#observabilidad)
17. [Pendiente / Roadmap](#pendiente--roadmap)

---

## Arquitectura General

```
                     ┌─────────────────────────────────────────────────────────────┐
                     │                    CAPA DE INFRAESTRUCTURA                  │
                     │                                                             │
                     │  ┌──────────────────────────┐  ┌──────────────────────┐    │
                     │  │  config-server      :8888 │  │  naming-server :8761 │    │
                     │  │  (native / git-repo)      │  │  (Eureka registry)   │    │
                     │  └──────────────────────────┘  └──────────────────────┘    │
                     └─────────────────────────────────────────────────────────────┘

Cliente / Proxy Vite
        │
        ▼
┌──────────────────┐
│   api-gateway    │  :8080  — JWT OAuth2 Resource Server + RBAC
│ (Spring Gateway) │  Rutas con balanceo de carga via lb://
└────────┬─────────┘
         │  elimina prefijo de ruta, enruta por primer segmento
         ├──► /auth-service/**             → auth-service            :8600
         ├──► /admin-service/**            → admin-service            :8100
         ├──► /authorization-service/**    → authorization-service    :8800
         ├──► /vault-service/**            → vault-service            :8900
         ├──► /audit-service/**            → audit-service            :8500
         ├──► /workflow-service/**         → workflow-service          :8200
         ├──► /compile-service/**          → compile-service           :8700
         ├──► /execution-service/**        → execution-service         :8300
         ├──► /tools-execution-service/**  → tools-execution-service   :8400
         ├──► /mcp-registry-service/**     → mcp-registry-service      :8950
         └──► /rag-service/**              → rag-service               :8410
                                            (inyecta identidad X-User-* desde el JWT)

Llamadas internas entre servicios (OpenFeign):
  execution-service   ──► compile-service            GET /compile/workflow/{id}
  execution-service   ──► tools-execution-service    POST /code/execute
  execution-service   ──► sandbox-lifecicle-service  POST /sandbox/exec  (por Eureka)
  execution-service   ──► ai-firewall                POST /api/firewall/...analyze (guardrail)
  compile-service     ──► workflow-service            GET /workflows/{id}
  compile-service     ──► workflow-service            GET /nodes/workflow/{id}
  mcp-registry-service──► vault-service              GET /secrets/{key}/reveal

Servicios Python (registrados en Eureka):
  sandbox-lifecicle-service  :8405  — gestión de contenedores Docker para ejecución de código
  rag-service                :8410  — Retrieval-Augmented Generation (backend configurable:
                                      MongoDB Atlas + Vertex AI en GCP / pgvector + Ollama on-prem)

Guardrails IA (Spring, interno — NO expuesto por el gateway):
  ai-firewall                :8415  — inspecciona prompts/outputs de los nodos IA

MCP (Model Context Protocol):
  gitlab-mcp              :3001  — servidor MCP de GitLab (streamable HTTP)
  mcp-registry-service    :8950  — registro y proxy de herramientas MCP
```

---

## Mapa de Servicios

| Servicio | Puerto (dev) | Lenguaje | Persistencia | Descripción breve |
|---|---|---|---|---|
| `spring-cloud-config-server` | 8888 | Java | — | Configuración centralizada para todos los servicios |
| `naming-server` | 8761 | Java | — | Registro y descubrimiento de servicios (Eureka) |
| `api-gateway` | 8080 | Java | — | Punto de entrada único — JWT, RBAC, load balancing |
| `auth-service` | 8600 | Java | PostgreSQL | Emite tokens JWT, gestiona credenciales |
| `admin-service` | 8100 | Java | PostgreSQL | CRUD de usuarios, roles, autoridades, departamentos |
| `workflow-service` | 8200 | Java | PostgreSQL | Definiciones de flujos de trabajo y nodos |
| `compile-service` | 8700 | Java | Sin estado | Compila grafos de workflow a objetos ADK |
| `execution-service` | 8300 | Java | PostgreSQL | Ejecuta workflows con Google ADK |
| `tools-execution-service` | 8400 | Java | PostgreSQL | Ejecución de código — delega a sandbox-lifecicle |
| `vault-service` | 8900 | Java | PostgreSQL | Almacenamiento cifrado de secretos (AES-GCM) |
| `audit-service` | 8500 | Java | PostgreSQL | Registro de auditoría y eventos de cumplimiento |
| `authorization-service` | 8800 | Java | Sin estado | Evaluación de autorización basada en políticas |
| `mcp-registry-service` | 8950 | Java | PostgreSQL | Registro y proxy de servidores MCP externos |
| `ai-firewall` | 8415 | Java | Sin estado | Guardrail: inspecciona prompts/outputs de nodos IA (interno, no vía gateway) |
| `sandbox-lifecicle-service` | 8405 | Python | Sin estado | Crea/destruye contenedores Docker aislados para code execution |
| `rag-service` | 8410 | Python | MongoDB Atlas / pgvector | RAG con backend configurable: MongoDB Atlas + Vertex AI (GCP) o pgvector + Ollama (on-prem) |
| `gitlab-mcp` | 3001 | Node.js | — | Servidor MCP que expone la API de GitLab como herramientas |

> En el perfil `prod`, todos los servicios Java excepto los de infraestructura usan `server.port=0` (puerto aleatorio). Los servicios se localizan entre sí mediante Eureka, por lo que el puerto real no importa.

---

## Stack Tecnológico

**Servicios Java / Spring Boot:**
- **Java 21** / Spring Boot 4.0.6 / Spring Cloud 2025.1.1
- **Spring Cloud Config** — configuración centralizada desde `git-local-config-repo/`
- **Spring Cloud Netflix Eureka** — registro y descubrimiento de servicios
- **Spring Cloud Gateway** (WebFlux) — API gateway reactivo con JWT y RBAC
- **Spring Cloud OpenFeign** — clientes HTTP declarativos entre servicios
- **Google ADK 1.0.0** — runtime de ejecución de agentes IA (LlmAgent, ParallelAgent, BaseAgent)
- **PostgreSQL 16** — base de datos principal (un schema por servicio con estado)
- **SpringDoc OpenAPI 3.0.1** — Swagger UI en `workflow-service`

**Servicios Python:**
- **FastAPI** + **Uvicorn** — framework web asíncrono
- **Docker SDK (docker-py)** — gestión de contenedores desde Python
- **RAG con backend conmutable** (`STORAGE_BACKEND`): **MongoDB Atlas Vector Search** + **Vertex AI** (embeddings + LLM Gemini) en el MVP de GCP, o **pgvector** + **Ollama** completamente on-premise. Drivers: `motor`/`pymongo` (Mongo) y `asyncpg`/`pgvector` (Postgres)
- **LangChain text-splitters** — chunking de documentos · **Alembic** — migraciones del backend pgvector

**MCP / Node.js:**
- **supergateway** — convierte servidores MCP stdio a streamable HTTP
- **@modelcontextprotocol/server-gitlab** — servidor MCP oficial de GitLab

---

## Infraestructura

### `spring-cloud-config-server` — Puerto 8888

**Qué hace:** Sirve la configuración de todos los microservicios de negocio desde un único repositorio local (`git-local-config-repo/`). Los servicios cargan su config al arrancar vía `spring.config.import`.

**Cómo funciona:**
- Funciona en modo `native` — lee archivos `.properties` del directorio montado `git-local-config-repo/`
- Cada servicio tiene dos archivos: `<servicio>.properties` (dev) y `<servicio>-prod.properties` (prod)
- En el perfil `prod`, los servicios usan `server.port=0` para puertos aleatorios (localizados por Eureka)

> `naming-server` y `api-gateway` NO usan el config-server — tienen su propio `application.properties` local porque son infraestructura que arranca antes que el config-server.

---

### `naming-server` — Puerto 8761

**Qué hace:** Registro central de servicios (Eureka Server). Cada microservicio se registra aquí al arrancar y consulta aquí para encontrar otros servicios.

**Por qué es importante:** Permite que los servicios se llamen entre sí por nombre (`lb://compile-service`) en lugar de por IP y puerto hardcodeado. Esto es lo que hace posible el balanceo de carga y la escalabilidad horizontal.

**Interfaz web:** `http://localhost:8761` — muestra todos los servicios registrados y su estado.

---

### `api-gateway` — Puerto 8080

**Qué hace:** Punto de entrada único para todo el tráfico externo. Hace tres cosas:

1. **Valida JWT** — decodifica el token Bearer, verifica la firma HS256 con `JWT_SECRET`
2. **Aplica RBAC** — extrae los claims `role`, `scope` y `authorities` del JWT y decide si la ruta está permitida
3. **Enruta** — elimina el prefijo de la ruta (`/auth-service` → `/`) y reenvía al servicio correcto con balanceo de carga

**Rutas de acceso público** (sin JWT): `POST /auth-service/authenticate`, `POST /auth-service/refresh`, `POST /auth-service/logout`, `/actuator/**`

> El `rag-service` (Python) confía en la identidad inyectada por el gateway: el `RagIdentityHeadersGatewayFilter` elimina cualquier cabecera `X-User-*` que mande el cliente y la reescribe a partir del JWT verificado antes de reenviar. El aislamiento por departamento se aplica aguas abajo con el claim `department`, no por rol.

---

## Servicios de Negocio (Spring Boot / Java)

### `auth-service` — Puerto 8600

**Qué hace:** Autenticación. El cliente envía usuario y contraseña (HTTP Basic), el servicio verifica las credenciales contra `auth_db` y devuelve un JWT firmado.

**Por qué existe separado de `admin-service`:** `auth-service` gestiona credenciales (email + hash de contraseña + rol + autoridades). `admin-service` gestiona la identidad de plataforma (nombre, departamento, perfiles de usuario). Son bases de datos distintas con responsabilidades distintas.

**JWT generado:**

| Parámetro | Valor |
|---|---|
| Algoritmo | HS256 |
| Emisor | `auth-service` |
| Expiración | 1800 s (30 min) |
| Secreto mínimo | 32 bytes (`JWT_SECRET`) |
| Claims incluidos | `sub`, `user_id`, `display_name`, `role`, `department`, `authorities`, `scope` |

**Estructura interna:**
```
auth-service/src/main/java/com/flabs/auth_service/
├── auth/
│   ├── domain/       # AuthUser, AuthUserDetails
│   ├── persistence/  # AuthUserEntity, AuthUserRepository
│   └── web/          # AuthController, AuthRequest/Response DTOs
└── config/           # SecurityConfig, JwtConfig
```

---

### `admin-service` — Puerto 8100

**Qué hace:** Gestiona la estructura organizativa de la plataforma: usuarios, roles, autoridades y departamentos. Es el CRUD de la configuración de acceso.

**Conceptos clave:**
- **Usuario** — identidad de plataforma (email, nombre, estado activo/inactivo)
- **Rol** — agrupa permisos amplios (`ROLE_ADMIN`, `ROLE_IT`, `ROLE_USER`). Un usuario solo puede tener un rol.
- **Autoridad** — permiso granular adicional (ej: `CAN_DEPLOY`, `CAN_MANAGE_SECRETS`). Un usuario puede tener muchas.
- **Departamento** — unidad organizativa. Un usuario pertenece a un departamento.

**Estructura interna:**
```
admin-service/src/main/java/com/flabs/admin_service/
├── user/           # UserEntity, UserController, UserService
├── role/           # RoleEntity, RoleController, RoleService
├── authority/      # AuthorityEntity, AuthorityController
├── department/     # DepartmentEntity, DepartmentController
└── shared/         # GlobalExceptionHandler, AOP logging
```

---

### `workflow-service` — Puerto 8200

**Qué hace:** Es el corazón de la plataforma. Almacena las **definiciones** de flujos de trabajo y sus nodos. Un workflow es un grafo dirigido — sus conexiones se guardan como una matriz de adyacencia en JSON.

**Conceptos clave:**

**Workflow:**
- Tiene un estado (`DRAFT` → `ACTIVE` → `INACTIVE` → `ARCHIVED`)
- Tiene un tipo de disparo: `MANUAL` (vía API), `CRON` (programado), `WEBHOOK` (por llamada externa)
- La `adjacencyMatrix` es un mapa JSON donde la clave es el UUID del nodo origen y el valor es la lista de UUIDs de nodos destino

**Nodo (Node):**

| Tipo | Descripción |
|---|---|
| `AI_NODE` | Llama a un modelo LLM (por defecto Gemini 2.5 Flash) con un prompt configurable |
| `HUMAN_IN_THE_LOOP_NODE` | Pausa la ejecución hasta que un humano apruebe o rechace |
| `TRIGGER_NODE` | Punto de entrada del workflow; recibe el mensaje inicial del usuario |
| `TRANSFORMATION_NODE` | Transforma datos entre nodos usando expresiones SpEL |
| `TOOL_NODE` | Llama a una herramienta o integración externa (API, función, etc.) |
| `CODE_NODE` | Ejecuta un fragmento de código Python o Node.js en un sandbox aislado |
| `RAG_NODE` | Hace Retrieval-Augmented Generation consultando el rag-service |
| `DECISION_NODE` | Ramificación condicional — evalúa una expresión SpEL y elige la rama siguiente |
| `PARALLEL_EXECUTION_NODE` | Ejecuta varios sub-nodos en paralelo (Google ADK ParallelAgent) |

**También expone esquemas (schema exports):** permiten exportar y reutilizar plantillas de nodos y workflows entre departamentos.

**Estructura interna:**
```
workflow-service/src/main/java/com/flabs/workflow_service/
├── workflow/
│   ├── domain/        # Workflow, WorkflowStatus enum
│   ├── persistence/   # WorkflowEntity, WorkflowRepository, WorkflowMapper
│   └── web/           # WorkflowController, DTOs
├── node/
│   ├── domain/
│   │   ├── enums/     # NodeType, TriggerType
│   │   └── model/     # Node, NodeSpec
│   ├── persistence/   # NodeEntity, NodeRepository, converters
│   └── web/           # NodeController, DTOs
└── schema/
    ├── persistence/   # NodeSchemaEntity, WorkflowSchemaEntity
    └── web/           # SchemaExportController
```

---

### `compile-service` — Puerto 8700

**Qué hace:** Es un servicio sin estado que toma la definición de un workflow (obtenida de `workflow-service`) y la transforma en un `CompiledWorkflow` que el execution-service puede ejecutar directamente.

**Por qué existe:** Separar compilación de ejecución permite cachear el resultado compilado, detectar errores en el grafo antes de ejecutarlo y desacoplar la representación de diseño (nodos y conexiones) de la representación de runtime (agentes ADK).

**Algoritmo de compilación (paso a paso):**

1. Obtiene `WorkflowResponse` y `List<NodeResponse>` de `workflow-service` vía Feign
2. Parsea el JSON de `adjacencyMatrix` → `List<CompiledEdge>`
3. Compila cada nodo con `NodeCompiler` → `List<CompiledNode>` (mapea tipo de nodo a tipo de agente ADK)
4. Normaliza `PARALLEL_EXECUTION_NODE`: resuelve los UUIDs de sus sub-nodos hijos
5. Determina `entryNodeId`: busca el primer `TRIGGER_NODE` habilitado; si no hay, el nodo sin aristas entrantes
6. Ejecuta el **algoritmo de Kahn (BFS de ordenación topológica)** para producir el orden de ejecución
7. Filtra nodos deshabilitados y nodos que son hijos de nodos paralelos (ya están anidados)
8. Calcula `sourceHash = hash(workflowId + version + adjacencyMatrix + orderedNodeIds)` — hash determinista que permite detectar si el workflow cambió
9. Devuelve `CompiledWorkflow { compiledId, workflowId, version, entryNodeId, trigger, executionOrder, nodes, edges }`

**Nota importante:** El compile-service también tiene acceso de lectura al vault (vía `VAULT_DB_NAME` y `VAULT_MASTER_KEY`) para resolver los secretos que los nodos necesitan durante la compilación.

**Estructura interna:**
```
compile-service/src/main/java/com/flabs/compile_service/
├── compiler/
│   ├── node/       # NodeCompiler — mapea Node → CompiledNode
│   └── workflow/   # WorkflowCompiler — orquesta la compilación completa
├── controller/     # CompilerController — GET /compile/workflow/{id}, /compile/node/{id}
├── model/          # CompiledWorkflow, CompiledNode, CompiledEdge, NodeSpecs
└── proxy/          # WorkflowServiceProxy — cliente Feign para workflow-service
```

---

### `execution-service` — Puerto 8300

**Qué hace:** Ejecuta los grafos de workflow compilados usando el runtime de Google ADK. Es el servicio más complejo del sistema porque contiene toda la lógica de runtime de los agentes.

**Flujo de ejecución:**

1. Recibe `WorkflowExecutionRequest` (`workflowId`, `userMessage`, `userId`, `sessionId`, `initialState`)
2. Llama a `compile-service` vía Feign para obtener el `CompiledWorkflow`
3. `CompiledNodeAgentFactory` convierte cada `CompiledNode` en su `BaseAgent` correspondiente de Google ADK:

| Tipo de nodo compilado | Agente ADK creado |
|---|---|
| `AI_NODE` | `LlmAgent` con modelo configurado (gemini-2.5-flash por defecto) |
| `CODE_NODE` | `SandboxedCodeNodeAgent` — llama a tools-execution-service/sandbox |
| `DECISION_NODE` | `DecisionNodeAgent` — evalúa expresiones SpEL para elegir rama |
| `HUMAN_IN_THE_LOOP_NODE` | `HumanInTheLoopNodeAgent` — pausa y espera input |
| `PARALLEL_EXECUTION_NODE` | `ParallelAgent` de Google ADK — ejecuta hijos en paralelo |
| `RAG_NODE` | `RagNodeAgent` — consulta rag-service |
| `TOOL_NODE` | `ToolNodeAgent` — invoca herramientas externas vía MCP |
| `TRANSFORMATION_NODE` | `TransformationNodeAgent` — aplica expresiones SpEL |
| `TRIGGER_NODE` | `TriggerNodeAgent` — nodo de entrada |

4. Construye `GraphWorkflowAgent` con: nodo de entrada, mapa de agentes por nodeId, y aristas por nodo origen
5. `AgentRunner.run(...)` entrega el grafo a Google ADK que coordina la ejecución
6. Devuelve `WorkflowExecutionResult { workflowId, finalOutput }`

**Para nodos `CODE_NODE`:** delega a `tools-execution-service` vía Feign:
- Envía: `{ nodeId, language, content, inputs, timeoutMillis, policy }`
- Recibe: `{ success, output, errorMessage, durationMillis, metadata }`

> La persistencia usa PostgreSQL (Cloud SQL `synapse-instance` en GCP). El esquema lo materializa Hibernate (`ddl-auto=update`); las **bases** `*_db` deben existir antes (ver [Bootstrap de bases de datos](#bootstrap-de-bases-de-datos-one-time)).

**Estructura interna:**
```
execution-service/src/main/java/com/flabs/execution_service/
├── controller/         # WorkflowExecutionController, NodeExecutionController
├── service/            # WorkflowExecutionService, NodeExecutionService
├── runner/             # AgentRunner — envía el grafo de agentes a Google ADK
├── runtime/
│   ├── agent/          # Una clase BaseAgent por tipo de nodo
│   ├── executor/       # SandboxExecutor, DecisionEvaluator, TransformationExecutor
│   └── factory/        # CompiledNodeAgentFactory — mapea CompiledNode → BaseAgent
├── model/              # WorkflowExecutionRequest/Result, CompiledWorkflow, CompiledNode
├── proxy/              # CompileServiceProxy, CodeExecutionProxy (Feign)
└── config/             # GoogleAiConfig, ExecutionRuntimeConfig
```

---

### `tools-execution-service` — Puerto 8400

**Qué hace:** Recibe solicitudes de ejecución de código desde `execution-service` y las delega a `sandbox-lifecicle-service` para su ejecución en contenedores Docker aislados.

**Flujo:** `execution-service` → `tools-execution-service` → `sandbox-lifecicle-service` → contenedor Docker

**Soporta:** Python y Node.js. Cada ejecución de código ocurre en un contenedor efímero con límites de memoria y CPU configurables.

---

### `vault-service` — Puerto 8900

**Qué hace:** Almacenamiento seguro de secretos. Cifra los valores con **AES-GCM** usando una clave maestra (`VAULT_MASTER_KEY`). Cada secreto tiene su propio `nonce` aleatorio para que dos secretos con el mismo valor produzcan ciphertexts diferentes.

**Casos de uso:**
- Claves de API para herramientas externas (ej: token de GitLab para MCP)
- Credenciales de bases de datos que usan los nodos
- Secretos de webhook para triggers

**Modelo de datos relevante:**

| Campo | Descripción |
|---|---|
| `secret_key` | Nombre único del secreto (ej: `gitlab.token`) |
| `scope` | Contexto de uso (ej: `mcp`, `workflow`, `tool`) |
| `owner_user_id` | Usuario propietario del secreto |
| `encrypted_value` | Valor cifrado con AES-GCM en Base64 |
| `nonce` | Nonce aleatorio de 12 bytes, en Base64 |

---

### `audit-service` — Puerto 8500

**Qué hace:** Registra eventos de auditoría y cumplimiento de la plataforma. Actualmente en andamiaje — la estructura base está en su lugar pero la lógica de negocio (listeners de eventos, controladores de escritura) está pendiente de implementación.

---

### `authorization-service` — Puerto 8800

**Qué hace:** Evaluación de autorización basada en políticas — capa adicional de autorización más allá del RBAC del gateway. Actualmente en andamiaje — el motor de políticas (almacenamiento y lenguaje de reglas) está pendiente de definición.

---

### `mcp-registry-service` — Puerto 8950

**Qué hace:** Registro de servidores MCP (Model Context Protocol). Almacena las conexiones a servidores MCP externos y actúa como proxy para descubrir y llamar herramientas.

**Qué es MCP:** Protocolo estándar que permite a los modelos de IA usar herramientas externas de forma uniforme. Un servidor MCP expone un catálogo de herramientas (funciones con inputs/outputs tipados) que los agentes IA pueden invocar.

**Funcionalidades:**
- CRUD de servidores MCP registrados
- Soporte de dos tipos de transporte: `SSE` (HTTP) y `STDIO` (proceso local)
- Descubrimiento de herramientas: `GET /mcp-servers/{id}/tools` → lista las tools disponibles en ese servidor
- Invocación de herramientas: `POST /mcp-servers/{id}/tools/{toolName}/call` → ejecuta la herramienta
- Integración con `vault-service` para resolver credenciales de autenticación de los servidores MCP
- **Auto-seed:** al arrancar, puede registrar automáticamente el servidor `gitlab-mcp` si `APP_MCP_SEED_GITLAB_ENABLED=true`

**Modelo de datos `mcp_servers`:**

| Campo | Descripción |
|---|---|
| `name` | Nombre único del servidor (ej: `gitlab`) |
| `transport_type` | `SSE` o `STDIO` |
| `url` | URL del servidor (para SSE/STREAMABLE_HTTP) |
| `command` / `args` | Comando y argumentos (para STDIO) |
| `auth_header_name` | Cabecera de autenticación (ej: `Authorization`) |
| `auth_secret_key` | Clave en vault-service que contiene el valor del secreto |
| `status` | `ACTIVE` o `INACTIVE` |

**Estructura interna:**
```
mcp-registry-service/src/main/java/com/flabs/mcp_registry_service/
├── server/
│   ├── McpServerController.java    # REST: CRUD + /tools + /tools/{name}/call
│   ├── McpServerService.java       # Lógica de negocio
│   ├── McpDiscoveryService.java    # Descubrimiento y llamada de herramientas
│   ├── McpServerEntity.java        # JPA entity — tabla mcp_servers
│   ├── McpServerSeeder.java        # Auto-registro de gitlab-mcp al arrancar
│   └── TransportType.java          # enum: SSE, STDIO, STREAMABLE_HTTP
└── proxy/
    └── VaultProxy.java             # Feign client para resolver secretos de auth
```

---

### `ai-firewall` — Puerto 8415

**Qué hace:** Guardrail de seguridad para el contenido que pasa por los nodos IA. Inspecciona prompts y salidas, aplicando un **motor de políticas determinista** (reglas configurables) y, opcionalmente, un **"judge agent"** (evaluación con LLM) cuando el riesgo supera un umbral. Devuelve un veredicto (`FirewallDecision`) con hallazgos y severidad.

**Cómo se integra:** Es un servicio **interno** — **no** está enrutado por el api-gateway. Lo consume `execution-service` vía Feign (cliente `ai-firewall`, path `/api/firewall`) durante la ejecución de workflows: antes de ejecutar (`/executions/preflight`), al analizar nodos/workflows (`/nodes/analyze`, `/workflows/analyze`) y al revisar salidas (`/outputs/analyze`). Si el veredicto bloquea, `execution-service` lanza `AiFirewallExecutionException`.

**Endpoints (`/api/firewall`):** `POST /workflows/analyze`, `/nodes/analyze`, `/executions/preflight`, `/outputs/analyze`, `/judge/evaluate`.

**Configuración (config-server, `ai-firewall.properties`):**

| Propiedad | Variable | Default | Descripción |
|---|---|---|---|
| `firewall.policy.judge-enabled` | `AI_FIREWALL_JUDGE_ENABLED` | `false` | Activa el judge-agent LLM |
| `firewall.policy.judge-risk-threshold` | `AI_FIREWALL_JUDGE_RISK_THRESHOLD` | `80` | Score de riesgo a partir del cual se invoca el judge |

---

## Servicios Python

### `sandbox-lifecicle-service` — Puerto 8405

**Qué hace:** Gestiona el ciclo de vida de contenedores Docker aislados para la ejecución segura de código. Recibe peticiones de `tools-execution-service` y crea contenedores efímeros para ejecutar código Python o Node.js.

**Por qué existe como servicio separado:** La creación y gestión de contenedores Docker requiere acceso al socket Docker del host (`/var/run/docker.sock`). Aislarlo en un servicio propio evita que la lógica de contenedores contamine los servicios Java y permite escalar o reemplazar la estrategia de sandboxing independientemente.

**Tecnologías:** FastAPI + Python + Docker SDK. Se registra en Eureka al arrancar.

**API (prefijo `/sandbox`):**

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/sandbox/containers` | Crea un nuevo contenedor sandbox (runtime, memory_mb, cpu_cores) |
| `POST` | `/sandbox/containers/{id}/exec` | Ejecuta código en un contenedor existente |
| `POST` | `/sandbox/exec` | Crea contenedor + ejecuta código en un solo paso (auto mode) |
| `POST` | `/sandbox/containers/{id}/exec/python` | Ejecuta código Python en contenedor específico |
| `POST` | `/sandbox/exec/python` | Crea contenedor Python + ejecuta código |
| `POST` | `/sandbox/containers/{id}/exec/nodejs` | Ejecuta código Node.js en contenedor específico |
| `POST` | `/sandbox/exec/nodejs` | Crea contenedor Node.js + ejecuta código |
| `POST` | `/sandbox/containers/{id}/stop` | Detiene un contenedor |
| `DELETE` | `/sandbox/containers/{id}` | Elimina un contenedor |
| `GET` | `/sandbox/containers` | Lista contenedores activos |
| `GET` | `/sandbox/health` | Health check |

**Parámetros de creación de sandbox:**
- `runtime`: `python` o `nodejs`
- `memory_mb`: 64–4096 MB (por defecto 256)
- `cpu_cores`: 0.1–4.0 (por defecto 0.5)

**Estructura interna:**
```
sandbox-lifecicle-service/
├── main.py                          # FastAPI app + registro Eureka
├── router/
│   └── sandbox_router.py            # Endpoints REST
├── service/
│   └── sandbox_execution_service.py # Lógica: create + exec en un paso
├── docker/
│   └── container_crud.py            # Operaciones CRUD sobre Docker SDK
└── models/
    └── container.py                 # Modelos Pydantic
```

---

### `rag-service` — Puerto 8410

**Qué hace:** Servicio de Retrieval-Augmented Generation con backend conmutable (cloud u on-premise). Permite subir documentos (PDFs, DOCX, XLSX…), indexarlos en una base de datos vectorial y luego hacer consultas en lenguaje natural que se responden usando los documentos como contexto.

**Backend conmutable (`STORAGE_BACKEND`):** El servicio soporta dos modos sin cambios de código:

| Modo | Storage | Embeddings + LLM | Cuándo |
|---|---|---|---|
| **Cloud** (MVP en GCP) | **MongoDB Atlas Vector Search** (`STORAGE_BACKEND=mongodb`) | **Vertex AI** (`text-multilingual-embedding-002` + `gemini-2.5-flash`), autenticado con la SA de la VM (ADC) | Despliegue actual en GCP |
| **On-premise** | **pgvector** (`STORAGE_BACKEND=pgvector`, default del código) | **Ollama** local (`bge-m3` + `llama3.1:8b`) | Cero coste por token, cero egreso de datos, entornos regulados |

> El despliegue de GCP fija `STORAGE_BACKEND=mongodb` y los modelos de Vertex en el `compose.yaml`; `MONGODB_URI` se inyecta desde Secret Manager. Los defaults del código (`config.py`) siguen siendo pgvector + Ollama para correr el servicio aislado on-premise.

**Tecnologías:** FastAPI · `motor`/`pymongo` (Mongo) o `asyncpg`/`pgvector` (Postgres) · Vertex AI / Ollama · LangChain text-splitters · PyPDF / python-docx / openpyxl. Se registra en Eureka al arrancar.

**Arquitectura interna:**

```
                    ┌─────────────────────────────────────────────┐
                    │              rag-service (FastAPI)           │
                    │                                             │
                    │   POST /v1/documents      ──► pipeline de   │
                    │   POST /v1/documents/json     ingesta:      │
                    │                               · parsea PDF  │
                    │                               · split chunks│
                    │                               · embeddings  │
                    │                               · upsert DB   │
                    │                                             │
                    │   POST /v1/retrieve       ──► pipeline de   │
                    │   POST /v1/ask                recuperación: │
                    │                               · embed query │
                    │                               · vector KNN   │
                    │                               · LLM answer  │
                    └───────────┬─────────────────────────────────┘
                                │  (STORAGE_BACKEND)
              ┌─────────────────┴─────────────────┐
              ▼ mongodb                            ▼ pgvector
   ┌────────────────────┐   ┌────────┐   ┌─────────────────┐   ┌─────────────────┐
   │ MongoDB Atlas      │   │ Vertex │   │ PostgreSQL       │   │ Ollama :11434    │
   │ Vector Search      │   │ AI     │   │ + pgvector ext.  │   │ bge-m3 (embed)   │
   │ documents/chunks   │   │ embed  │   │ documents        │   │ llama3.1:8b (LLM)│
   │ chunks_vector_idx  │   │ + LLM  │   │ chunks (vector)  │   └─────────────────┘
   └────────────────────┘   └────────┘   │ embedding_cache  │
        ▲ MVP en GCP ▲                    └─────────────────┘
                                              ▲ on-premise ▲
```

**API:**

| Método | Ruta | Descripción |
|---|---|---|
| `POST` | `/v1/documents` | Sube un documento (multipart PDF). Devuelve `202 { document_id, status: "queued" }`. La ingesta es asíncrona. |
| `POST` | `/v1/documents/json` | Sube documento en JSON con contenido en Base64. Para callers no-browser. |
| `GET` | `/v1/documents/{id}` | Estado de ingesta: `queued` → `processing` → `ready` / `failed` |
| `GET` | `/v1/documents` | Lista paginada de documentos |
| `DELETE` | `/v1/documents/{id}` | Elimina documento y todos sus chunks (cascade) |
| `POST` | `/v1/retrieve` | Búsqueda semántica — devuelve los top-K chunks más similares a la query |
| `POST` | `/v1/ask` | RAG completo — recupera chunks + llama al LLM y devuelve respuesta con citas |
| `GET` | `/health` | Health check |

**Mecanismos de eficiencia:**
- **SHA-256 embedding cache** — texto idéntico se embede exactamente una vez, siempre
- **Batched embeddings** — un request al proveedor (Vertex AI / Ollama) por lote de `EMBEDDING_BATCH_SIZE` chunks
- **Token budget** — devuelve chunks hasta agotar `MAX_CONTEXT_TOKENS` para no sobrepasar el contexto del LLM
- **Similarity threshold** — filtra chunks irrelevantes antes de pasarlos al LLM

**Variables de configuración clave:**

| Variable | Default (código) | Valor en GCP | Descripción |
|---|---|---|---|
| `STORAGE_BACKEND` | `pgvector` | `mongodb` | Backend de almacenamiento de vectores |
| `MONGODB_URI` | — | (Secret Manager) | Conexión a MongoDB Atlas (solo modo `mongodb`) |
| `MONGODB_DATABASE` / `MONGODB_VECTOR_INDEX` | `rag_db` / `chunks_vector_idx` | `rag_db_vertex` / `chunks_vector_idx` | BD e índice vectorial de Atlas |
| `GOOGLE_CLOUD_PROJECT` / `VERTEX_LOCATION` | — | `synapse-497517` / `us-central1` | Proyecto y región de Vertex AI |
| `EMBEDDING_MODEL` | `bge-m3` | `text-multilingual-embedding-002` | Modelo de embeddings (1024 dims) |
| `LLM_MODEL` | `llama3.1:8b` | `gemini-2.5-flash` | Modelo LLM para respuestas |
| `HYBRID_ENABLED` | `false` | `true` | Recuperación híbrida (vector + BM25 con RRF) |
| `RERANK_ENABLED` / `RERANK_PROVIDER` | `false` / `llm` | `false` / `vertex` | Reranker opcional sobre los candidatos |
| `CHUNK_SIZE` | `800` | — | Caracteres por chunk |
| `DEFAULT_TOP_K` | `5` | — | Máximo de chunks por consulta |
| `DEFAULT_SIMILARITY_THRESHOLD` | `0.6` | — | Umbral mínimo de similitud coseno |
| `MAX_CONTEXT_TOKENS` | `2000` | — | Budget de tokens de contexto para el LLM |
| `GATEWAY_SHARED_TOKEN` | `""` | (opcional) | Secreto que prueba que el request vino del gateway; vacío = desactivado |

**Estructura interna:**
```
rag-service/src/rag_service/
├── main.py                    # FastAPI app + registro Eureka
├── config.py                  # Todas las variables de entorno
├── api/
│   ├── documents.py           # Upload, list, get, delete
│   ├── retrieve.py            # POST /v1/retrieve
│   └── ask.py                 # POST /v1/ask
├── application/
│   ├── ingestion.py           # Pipeline: parse → split → embed → upsert
│   └── retrieval.py           # Pipeline: embed query → pgvector KNN → format
├── llm/
│   ├── factory.py             # Crea el cliente LLM según provider
│   ├── ollama.py              # Implementación Ollama
│   └── prompt.py              # Plantilla de prompt RAG
└── domain/
    └── models.py              # Document, Chunk, RetrievalResult
```

---

## Servicios MCP

### `gitlab-mcp` — Puerto 3001

**Qué hace:** Envuelve el servidor MCP oficial de GitLab (`@modelcontextprotocol/server-gitlab`) y lo expone como endpoint HTTP streamable en `/mcp`.

**Por qué:** El servidor MCP de GitLab solo funciona en modo stdio (proceso local). `supergateway` actúa como bridge, convirtiendo esa comunicación stdio en una API HTTP que puede consumir cualquier cliente MCP de la red Docker.

**Uso:** `mcp-registry-service` lo registra automáticamente como `gitlab` (tipo `STREAMABLE_HTTP`, URL `http://gitlab-mcp:3001/mcp`) al arrancar.

**Variables necesarias:**
- `GITLAB_PERSONAL_ACCESS_TOKEN` — token de acceso personal de GitLab
- `GITLAB_API_URL` — URL de la API de GitLab (por defecto `https://gitlab.com/api/v4`)

---

## Seguridad

### Autenticación JWT

```
1. Cliente  → POST /auth-service/authenticate   (Authorization: Basic base64(email:password))
2. Gateway  → ruta pública, no verifica JWT
3. auth-service → verifica credenciales en auth_db, construye JWT HS256 (30 min)
4. Cliente recibe: { token, user_id, display_name, role, department, authorities }
5. Todas las peticiones siguientes: Authorization: Bearer <token>
```

El Gateway extrae del JWT los claims `role`, `scope` y `authorities` y construye los objetos `GrantedAuthority` de Spring Security.

### Control de Acceso Basado en Roles (RBAC)

| Rol | Acceso |
|---|---|
| `ROLE_ADMIN` | Acceso completo a todas las rutas |
| `ROLE_IT` | `vault-service`, `compile-service`, `tools-execution-service`, `workflow-service`, `execution-service`, `mcp-registry-service` (solo GET + `user-connections`), `rag-service`, y lectura (GET) de `admin-service` `departments`/`roles`/`authorities` |
| `ROLE_USER` | `workflow-service` (salvo `llm-models`, que es ADMIN), `execution-service`, `rag-service`, `mcp-registry-service/user-connections` |
| Cualquier autenticado | `rag-service/**` (el aislamiento por departamento se aplica aguas abajo con el claim `department`) |
| Público | `POST /auth-service/authenticate`, `/refresh`, `/logout`, `/actuator/**` |

---

## API Reference

Todas las rutas son tal como las ve el cliente, a través del Gateway en `:8080`.

### `auth-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST` | `/auth-service/authenticate` | Público | HTTP Basic → JWT |
| `POST` | `/auth-service/refresh` | Público | Renueva el JWT |
| `POST` | `/auth-service/logout` | Público | Cierra sesión / invalida token |
| `GET` | `/auth-service/users` | ADMIN | Listar usuarios |
| `GET` | `/auth-service/users/{id}` | ADMIN | Obtener usuario |
| `POST` | `/auth-service/users` | ADMIN | Crear usuario |
| `PUT` | `/auth-service/users/{id}` | ADMIN | Actualizar usuario |
| `PATCH` | `/auth-service/users/{id}` | ADMIN | Activar/desactivar usuario |

### `admin-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST/GET/PUT/DELETE` | `/admin-service/users/**` | ADMIN | CRUD de usuarios de plataforma |
| `POST/GET/PUT/DELETE` | `/admin-service/roles/**` | ADMIN | CRUD de roles |
| `POST/GET/PUT/DELETE` | `/admin-service/authorities/**` | ADMIN | CRUD de autoridades |
| `GET` | `/admin-service/departments`, `/departments/{id}` | ADMIN, IT | Consultar departamentos |
| `POST/PUT/DELETE` | `/admin-service/departments/**` | ADMIN | Gestionar departamentos |
| `PUT/DELETE` | `/admin-service/users/{userId}/roles` | ADMIN | Asignar/eliminar rol |
| `PUT/DELETE` | `/admin-service/users/{userId}/authorities` | ADMIN | Asignar/eliminar autoridad |
| `PUT/DELETE` | `/admin-service/users/{userId}/departments` | ADMIN | Asignar/eliminar departamento |

### `workflow-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST/GET/PUT/DELETE` | `/workflow-service/workflows/**` | ADMIN, IT, USER | CRUD de workflows |
| `POST/GET/PUT/DELETE` | `/workflow-service/nodes/**` | ADMIN, IT, USER | CRUD de nodos |
| `GET` | `/workflow-service/nodes/workflow/{workflowId}` | ADMIN, IT, USER | Listar nodos de un workflow |
| `POST/GET/DELETE` | `/workflow-service/schemas/**` | ADMIN, IT, USER | Exportaciones de esquemas |

### `compile-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `GET` | `/compile-service/compile/workflow/{workflowId}` | ADMIN, IT | Compila workflow completo → `CompiledWorkflow` |
| `GET` | `/compile-service/compile/node/{nodeId}` | ADMIN, IT | Compila nodo individual → `AdkLlmNode` |

### `execution-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST` | `/execution-service/execute/workflow/{workflowId}` | ADMIN, IT, USER | Ejecuta un workflow. Body: `{ userMessage, userId, sessionId, initialState }` |
| `POST` | `/execution-service/execute/node/{nodeId}` | ADMIN, IT, USER | Ejecuta un nodo individual |

### `tools-execution-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST` | `/tools-execution-service/code/execute` | ADMIN, IT | Ejecuta código. Body: `{ nodeId, language, content, inputs, timeoutMillis, policy }`. Respuesta: `{ success, output, errorMessage, durationMillis, metadata }` |

### `vault-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `GET` | `/vault-service/secrets` | ADMIN, IT | Listar secretos (sin revelar valores) |
| `GET` | `/vault-service/secrets/{key}/reveal` | ADMIN, IT | Obtener valor descifrado |
| `POST` | `/vault-service/secrets` | ADMIN, IT | Crear o actualizar secreto (upsert) |
| `DELETE` | `/vault-service/secrets/{key}` | ADMIN, IT | Eliminar secreto |

### `mcp-registry-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `GET` | `/mcp-registry-service/mcp-servers` | ADMIN, IT | Listar servidores MCP registrados |
| `GET` | `/mcp-registry-service/mcp-servers/{id}` | ADMIN, IT | Obtener servidor por ID |
| `POST` | `/mcp-registry-service/mcp-servers` | ADMIN | Registrar nuevo servidor MCP |
| `PUT` | `/mcp-registry-service/mcp-servers/{id}` | ADMIN | Actualizar servidor |
| `PATCH` | `/mcp-registry-service/mcp-servers/{id}/status` | ADMIN | Activar/desactivar servidor |
| `DELETE` | `/mcp-registry-service/mcp-servers/{id}` | ADMIN | Eliminar servidor |
| `GET` | `/mcp-registry-service/mcp-servers/{id}/tools` | ADMIN, IT | Descubrir herramientas del servidor |
| `POST` | `/mcp-registry-service/mcp-servers/{id}/tools/{toolName}/call` | ADMIN, IT | Invocar una herramienta |

### `authorization-service`

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `GET` | `/authorization-service/policies` | ADMIN | Listar políticas |
| `POST` | `/authorization-service/authorize` | ADMIN | Evaluar solicitud contra políticas |

### `rag-service`

Enrutado por el gateway en `/rag-service/**` (el gateway inyecta la identidad `X-User-*` desde el JWT). Acceso para cualquier usuario autenticado.

| Método | Ruta | Rol | Descripción |
|---|---|---|---|
| `POST` | `/rag-service/v1/documents` | Autenticado | Sube un documento (multipart). Ingesta asíncrona → `202` |
| `POST` | `/rag-service/v1/documents/json` | Autenticado | Sube documento en JSON (contenido Base64) |
| `GET` | `/rag-service/v1/documents`, `/v1/documents/{id}` | Autenticado | Listar / estado de ingesta |
| `DELETE` | `/rag-service/v1/documents/{id}` | Autenticado | Elimina documento y sus chunks |
| `POST` | `/rag-service/v1/retrieve` | Autenticado | Búsqueda semántica (top-K chunks) |
| `POST` | `/rag-service/v1/ask` | Autenticado | RAG completo (recupera + LLM con citas) |

---

## Modelo de Datos

### `workflow_db` — workflow-service

```
workflows
  id               UUID PK
  proyecto_id      UUID
  agente_id        UUID
  creado_por       UUID
  nombre           VARCHAR(180) NOT NULL
  descripcion      TEXT
  version          INTEGER NOT NULL
  estado           VARCHAR(30)          -- DRAFT | ACTIVE | INACTIVE | ARCHIVED
  trigger_type     VARCHAR(30)          -- MANUAL | CRON | WEBHOOK
  cron_expression  VARCHAR(60)
  webhook_secret   VARCHAR(255)
  adjacency_matrix TEXT (JSON)          -- { "nodeUUID": ["nodeUUID", ...], ... }
  created_at       TIMESTAMP
  updated_at       TIMESTAMP

nodes
  id               UUID PK
  name             VARCHAR(150) NOT NULL
  type             VARCHAR(50) NOT NULL  -- NodeType enum
  position_x       INTEGER NOT NULL
  position_y       INTEGER NOT NULL
  description      VARCHAR(2000)
  enabled          BOOLEAN NOT NULL
  timeout          INTEGER NOT NULL      -- segundos
  max_retries      INTEGER NOT NULL
  retry_delay      INTEGER NOT NULL
  workflow_id      UUID FK → workflows.id

node_schema_exports
  id               UUID PK
  department       VARCHAR
  name             VARCHAR
  frontend_type    VARCHAR
  node_data        JSON
  created_at       TIMESTAMP

workflow_schema_exports
  id               UUID PK
  department       VARCHAR
  name             VARCHAR
  workflow_id      UUID
  created_at       TIMESTAMP
```

### `auth_db` — auth-service

```
auth_users
  id               UUID PK
  email            VARCHAR UNIQUE NOT NULL
  display_name     VARCHAR
  password_hash    VARCHAR NOT NULL       -- BCrypt
  role_code        VARCHAR                -- ROLE_ADMIN | ROLE_IT | ROLE_USER
  department_code  VARCHAR
  authority_codes  COLLECTION<VARCHAR>    -- ElementCollection
  active           BOOLEAN
  created_at       TIMESTAMP
  updated_at       TIMESTAMP
```

### `admin_db` — admin-service

```
users               id, email, display_name, status, created_by, updated_by, created_at, updated_at
roles               id, code (UNIQUE), name, description, created_at, updated_at
authorities         id, code (UNIQUE), name, description, created_at, updated_at
departments         id, code (UNIQUE), name, description, created_at, updated_at

user_roles          (user_id, role_id) PK — UNIQUE en user_id (un usuario, un rol)
                    assigned_by UUID, assigned_at TIMESTAMP

user_authorities    (user_id, authority_id) PK
                    assigned_by UUID, assigned_at TIMESTAMP, expires_at TIMESTAMP

user_departments    (user_id, department_id) PK — UNIQUE en user_id
                    assigned_by UUID, assigned_at TIMESTAMP
```

### `vault_db` — vault-service

```
vault_secrets
  id               UUID PK
  secret_key       VARCHAR(160) UNIQUE NOT NULL
  scope            VARCHAR(120)
  owner_user_id    UUID
  description      VARCHAR(255)
  encrypted_value  TEXT NOT NULL       -- AES-GCM, Base64
  nonce            VARCHAR(64) NOT NULL -- 12 bytes, Base64
  created_at       TIMESTAMP
  updated_at       TIMESTAMP
```

### `mcp_registry_db` — mcp-registry-service

```
mcp_servers
  id               UUID PK
  name             VARCHAR(120) UNIQUE NOT NULL
  description      VARCHAR(500)
  transport_type   VARCHAR(20) NOT NULL  -- SSE | STDIO | STREAMABLE_HTTP
  url              VARCHAR(500)          -- para SSE/STREAMABLE_HTTP
  command          VARCHAR(255)          -- para STDIO
  args             TEXT (JSON array)     -- argumentos del comando STDIO
  auth_header_name VARCHAR(120)          -- ej: "Authorization"
  auth_secret_key  VARCHAR(160)          -- clave en vault-service
  status           VARCHAR(10) NOT NULL  -- ACTIVE | INACTIVE
  created_by       UUID
  created_at       TIMESTAMP
  updated_at       TIMESTAMP
```

### `rag_db` — rag-service

El esquema lógico es el mismo en ambos backends; cambia el motor. **En GCP (modo `mongodb`)** son **colecciones de MongoDB Atlas** (`documents`, `chunks`) sobre la BD `rag_db_vertex`, con el índice **Atlas Vector Search** `chunks_vector_idx` (y `chunks_text_idx` BM25 si `HYBRID_ENABLED`). **On-premise (modo `pgvector`)** son tablas PostgreSQL con la extensión `pgvector` (esquema abajo, gestionado por Alembic):

```
documents
  id               UUID PK
  filename         VARCHAR NOT NULL
  content_type     VARCHAR
  raw_bytes        BYTEA
  status           VARCHAR        -- queued | processing | ready | failed
  error_message    TEXT
  metadata         JSONB
  chunks_count     INTEGER
  created_at       TIMESTAMP
  updated_at       TIMESTAMP

chunks
  id               UUID PK
  document_id      UUID FK → documents.id (ON DELETE CASCADE)
  content          TEXT NOT NULL
  embedding        vector(1024)   -- HNSW index para búsqueda KNN
  chunk_index      INTEGER
  created_at       TIMESTAMP

embedding_cache
  content_hash     VARCHAR(64) PK  -- SHA-256 del texto
  embedding        vector(1024)
  created_at       TIMESTAMP
```

---

## Flujo de Ejecución

### 1. Autenticación

```
Cliente → POST /auth-service/authenticate (Basic auth)
        → auth-service verifica en auth_db
        → retorna JWT HS256 con claims: user_id, role, department, authorities
```

### 2. Ejecución de un Workflow

```
Cliente → POST /execution-service/execute/workflow/{id}
          Body: { userMessage, userId, sessionId, initialState }
          Header: Authorization: Bearer <JWT>

api-gateway:
  1. Valida JWT (HS256 con JWT_SECRET)
  2. Verifica rol (ADMIN | IT | USER)
  3. Enruta lb://execution-service

execution-service:
  1. Feign → compile-service/compile/workflow/{id}
     compile-service:
       a. Feign → workflow-service/workflows/{id}
       b. Feign → workflow-service/nodes/workflow/{id}
       c. Parsea adjacencyMatrix → List<CompiledEdge>
       d. Compila cada nodo → List<CompiledNode>
       e. Ordenación topológica (Kahn BFS)
       f. Calcula sourceHash
       g. Retorna CompiledWorkflow

  2. Guardrail → Feign → ai-firewall/api/firewall/executions/preflight
     (inspecciona el workflow/prompts; si el veredicto bloquea → AiFirewallExecutionException)
  3. CompiledNodeAgentFactory → crea BaseAgent de ADK por cada nodo
  4. Construye GraphWorkflowAgent
  5. AgentRunner.run() → Google ADK ejecuta el grafo
     (ai-firewall puede re-analizar salidas vía /api/firewall/outputs/analyze)

  Para CODE_NODE:
    execution-service → tools-execution-service/code/execute
    tools-execution-service → sandbox-lifecicle-service/sandbox/exec
    sandbox-lifecicle-service → crea/reutiliza contenedor Docker → ejecuta código

  Para RAG_NODE:
    execution-service → rag-service/v1/ask

  Para TOOL_NODE con MCP:
    execution-service → mcp-registry-service/mcp-servers/{id}/tools/{name}/call
    mcp-registry-service → servidor MCP externo (ej: gitlab-mcp)

5. Retorna WorkflowExecutionResult { workflowId, finalOutput }
```

### 3. Orden de Arranque (Docker Compose)

```
Cloud SQL `synapse-instance` (externo, Cloud SQL) ── no es un contenedor del compose
config-server (started)
  └─► naming-server (started)
        ├─► auth-service            (restart: on-failure)
        ├─► workflow-service         (restart: on-failure)
        │     └─► compile-service    (restart: on-failure)
        │           └─► execution-service  (restart: on-failure)
        │                 ▲ (también espera sandbox-lifecicle-service y ai-firewall)
        ├─► admin-service            (restart: on-failure)
        ├─► audit-service            (restart: on-failure)
        ├─► tools-execution-service  (restart: on-failure)
        ├─► authorization-service    (restart: on-failure)
        ├─► ai-firewall              (restart: on-failure)
        ├─► vault-service            (restart: on-failure)
        ├─► mcp-registry-service     (restart: on-failure)
        └─► api-gateway              (restart: on-failure)

naming-server (started)
  ├─► sandbox-lifecicle-service   (Python/FastAPI)
  └─► rag-service                 (Python/FastAPI — solo vía gateway)

gitlab-mcp  (Node.js — standalone, no depende de naming-server)
```

> El `compose.yaml` de producción **no** incluye un contenedor PostgreSQL: los servicios con estado apuntan a Cloud SQL vía `${DB_HOST}`/`${DB_PORT}`. Todas las dependencias usan `condition: service_started` (no `service_healthy`), porque `config-server`/`naming-server` corren en imágenes Paketo "tiny" sin shell para healthcheck.

> `config-server` y `naming-server` usan la imagen Paketo "tiny" (sin shell ni wget), por lo que sus healthchecks están deshabilitados. Los servicios dependientes usan `condition: service_started` + `restart: on-failure`.

---

## Primeros Pasos

### Requisitos Previos

- Docker + Docker Compose v2
- Java 21 (solo para desarrollo local sin Docker)
- Maven 3.9+

### Opción A — Docker Compose (recomendado)

```bash
# 1. Copia el entorno y completa las credenciales
cp .env.example .env

# 2. Arranca todo
make up

# 3. Verifica el estado
make ps
```

Los servicios tardan ~30-60 s en arrancar. Primero levantan `config-server` y `naming-server`; el resto dependen de ellos con `condition: service_started` + `restart: on-failure` (reintentan hasta que la infraestructura responde). La base de datos es externa (Cloud SQL en GCP); el `compose.yaml` no incluye un contenedor PostgreSQL.

**URLs útiles tras `make up`:**

| Servicio | URL |
|---|---|
| API Gateway | http://localhost:8080 |
| Eureka Dashboard | http://localhost:8761 |
| Config Server | http://localhost:8888 |
| Grafana | http://localhost:3000 |
| Prometheus | http://localhost:9090 |
| RAG Service | solo vía gateway: `http://localhost:8080/rag-service/...` (no publica puerto al host) |
| Sandbox Service | http://localhost:8405 |
| GitLab MCP | http://localhost:3001/mcp |

### Opción B — Script Bash (JVM local)

Útil para iteraciones rápidas sin reconstruir imágenes Docker. Requiere Java 21, Maven 3.9+ y `alacritty`.

```bash
# Compila todos los servicios y lanza cada uno en su propia terminal Alacritty
./scripts/start.sh

# Omite compilación si los JARs ya están actualizados
./scripts/start.sh --skip-build

# Usa un perfil Spring específico (por defecto: dev)
./scripts/start.sh --profile prod
```

El orden de arranque importa — los servicios de infraestructura deben estar listos primero:

```
config-server (8888) → naming-server (8761) → microservicios → api-gateway (8080)
```

### Comandos del Makefile

```bash
make up             # Inicia todos los contenedores
make down           # Detiene todos los contenedores
make restart        # Reinicia todos los contenedores
make build          # Reconstruye todas las imágenes
make logs           # Sigue todos los logs
make ps             # Muestra los contenedores en ejecución
make clean          # Detiene + borra volúmenes  ⚠ DESTRUCTIVO

make up-infra       # Solo Postgres + Config Server
make up-obs         # Solo el stack de observabilidad (Grafana, Prometheus, Loki, Tempo)
make up-services    # Todos los microservicios (requiere infra activa)

make logs-<svc>     # Sigue logs de un servicio (ej: make logs-workflow-service)
make build-<svc>    # Reconstruye imagen de un servicio
make restart-<svc>  # Reinicia un servicio

make db-shell       # Abre psql dentro del contenedor Postgres
```

### Desarrollo local de un servicio con Postgres en Docker

```bash
# Inicia solo Postgres
docker run --name some-postgres \
  -e POSTGRES_PASSWORD=mysecretpassword \
  -p 5432:5432 \
  -d postgres

# Arranca un servicio específico localmente
cd workflow-service
./mvnw spring-boot:run
```

Las variables `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` y `CONFIG_SERVER_URI` sobreescriben los valores por defecto de `application.properties`.

---

## Configuración y Variables de Entorno

Los microservicios Java cargan su configuración desde `config-server` al arrancar vía `spring.config.import`. El config-server lee los archivos de `git-local-config-repo/` (modo `native`).

**`naming-server` y `api-gateway` no usan config-server** — tienen su propio `application.properties` porque deben arrancar antes que el config-server.

### Variables de entorno (`.env`)

El `.env` se compone en dos capas (ver [Deploy en GCP & CI/CD](#identidad-y-secretos)): la config **no sensible** vive versionada en `.env.base`, y los **7 secretos** (`DB_PASSWORD`, `JWT_SECRET`, `VAULT_MASTER_KEY`, `GOOGLE_API_KEY`, `GITLAB_PERSONAL_ACCESS_TOKEN`, `MICROSOFT_GRAPH_ACCESS_TOKEN`, `MONGODB_URI`) se inyectan desde **Secret Manager** con `scripts/fetch-secrets.sh`. Usa `.env.example` como plantilla para correr localmente.

| Variable | Usada por | Descripción |
|---|---|---|
| `POSTGRES_USER` / `POSTGRES_PASSWORD` / `POSTGRES_DB` | (legacy) | Solo para un Postgres local de dev; el `compose.yaml` de prod usa Cloud SQL y no los consume |
| `AUTH_DB_NAME` | auth-service | Nombre de la BD de autenticación (`auth_db`) |
| `WORKFLOW_DB_NAME` | workflow-service | (`workflow_db`) |
| `ADMIN_DB_NAME` | admin-service | (`admin_db`) |
| `EXECUTION_DB_NAME` | execution-service | (`execution_db`) |
| `AUDIT_DB_NAME` | audit-service | (`audit_db`) |
| `TOOLS_DB_NAME` | tools-execution-service | (`tools_db`) |
| `VAULT_DB_NAME` | vault-service, compile-service | (`vault_db`) |
| `MCP_REGISTRY_DB_NAME` | mcp-registry-service | (`mcp_registry_db`) |
| `DB_USER` | todos los servicios JPA | Usuario de aplicación de BD |
| `DB_PASSWORD` | todos los servicios JPA | Contraseña de aplicación de BD |
| `JWT_SECRET` | auth-service, api-gateway | Secreto HS256 compartido (mínimo 32 bytes) |
| `VAULT_MASTER_KEY` | vault-service, compile-service | Clave maestra AES-GCM (mínimo 32 bytes) |
| `GOOGLE_API_KEY` | execution-service | API key de Google AI (Gemini) — **secreto** |
| `COMPILE_AI_DEFAULT_MODEL` | compile-service | Modelo por defecto (gemini-2.5-flash) |
| `EXECUTION_AI_DEFAULT_MODEL` | execution-service | Modelo por defecto para AI_NODE |
| `STORAGE_BACKEND` | rag-service | `mongodb` (GCP) o `pgvector` (on-prem) |
| `MONGODB_URI` | rag-service | Conexión a MongoDB Atlas (modo `mongodb`) — **secreto** |
| `MONGODB_DATABASE` / `MONGODB_VECTOR_INDEX` | rag-service | BD e índice Atlas Vector Search |
| `GOOGLE_CLOUD_PROJECT` / `VERTEX_LOCATION` | rag-service | Proyecto y región de Vertex AI (embeddings + LLM) |
| `EMBEDDING_MODEL` / `LLM_MODEL` | rag-service | Modelos de embeddings y LLM (Vertex u Ollama) |
| `HYBRID_ENABLED` / `RERANK_ENABLED` / `RERANK_PROVIDER` | rag-service | Recuperación híbrida y reranker |
| `GATEWAY_SHARED_TOKEN` | api-gateway, rag-service | Token que prueba que el request pasó por el gateway (vacío = off) |
| `MICROSOFT_GRAPH_ACCESS_TOKEN` / `MICROSOFT_GRAPH_USER_ID` | integraciones MS Graph | Token (**secreto**) e ID de usuario de Microsoft Graph |
| `CONFIG_SERVER_URL` | todos los servicios Java | `http://spring-cloud-config-server:8888` |
| `EUREKA_URL` | todos los servicios | `http://naming-server:8761/eureka` |
| `GITLAB_PERSONAL_ACCESS_TOKEN` | gitlab-mcp | Token de acceso personal de GitLab — **secreto** |
| `GITLAB_API_URL` | gitlab-mcp | URL de la API de GitLab |
| `APP_MCP_SEED_GITLAB_ENABLED` | mcp-registry-service | Auto-registra gitlab-mcp al arrancar (true/false) |
| `AI_FIREWALL_JUDGE_ENABLED` / `AI_FIREWALL_JUDGE_RISK_THRESHOLD` | ai-firewall | Activa el judge-agent LLM y su umbral de riesgo |
| `OBSERVABILITY_GRAFANA_BASE_URL` / `GRAFANA_SERVE_FROM_SUBPATH` | grafana, observability | URL base de Grafana tras nginx (`/grafana`) y servir desde sub-path |
| `GRAFANA_USER` / `GRAFANA_PASSWORD` | grafana | Credenciales de Grafana |
| `REGISTRY` / `TAG` | compose | Artifact Registry y tag de imagen (los fija el deploy) |
| `PORT_*` | compose | Asignaciones de puertos del host |

### Puertos de infraestructura (fijos, desde su propio `application.properties`)

| Servicio | Puerto | Fuente |
|---|---|---|
| `config-server` | 8888 | `spring-cloud-config-server/src/main/resources/application.properties` |
| `naming-server` | 8761 | `naming-server/src/main/resources/application.properties` |
| `api-gateway` | 8080 | `api-gateway/src/main/resources/application.properties` |

---

## Deploy en GCP & CI/CD

El MVP corre en **Google Cloud Platform**, proyecto `synapse-497517`, región `northamerica-south1`. El pipeline es **GitHub Actions → Artifact Registry → VM (Docker Compose)**, con autenticación *keyless* vía Workload Identity Federation y secretos en Secret Manager.

### Topología de infraestructura

| Recurso | Detalle |
|---|---|
| **Proyecto / Región** | `synapse-497517` · `northamerica-south1` (zona `-a`) |
| **VPC** | `synapse-vpc` (custom), subred `synapse-subnet-nas1` `10.10.0.0/20` |
| **Cloud SQL** | `synapse-instance` (PostgreSQL 16). IP privada **`10.60.0.3`** vía Private Service Access; pública `34.51.3.34`. Usuario de apps `flabs` (con grants explícitos sobre las `*_db`, **no** superusuario). |
| **VM** | `synapse-vm` (e2-standard-8, Debian 12). Internal `10.10.0.2`. Docker + Compose v2. **App en `/opt/synapse`**. |
| **Firewall** | Solo expone el puerto **8080** (api-gateway). SSH únicamente por **IAP** (sin IP pública para administración). |
| **Artifact Registry** | `northamerica-south1-docker.pkg.dev/synapse-497517/synapse` |
| **RAG** | No usa Cloud SQL: MongoDB Atlas + Vertex AI. |

> Los 6 servicios Spring con persistencia apuntan a Cloud SQL vía `${DB_HOST}=10.60.0.3` / `${DB_PORT}=5432` del `.env`. No hay contenedor Postgres local en el `compose.yaml` de producción.

### Identidad y secretos

- **Deploy (CI):** Workload Identity Federation. GitHub Actions intercambia su OIDC token por credenciales de la SA `github-deployer@synapse-497517.iam.gserviceaccount.com` mediante el pool `github-pool` / provider `github-provider`. **No hay llaves JSON** en el repo ni en secrets de GitHub.
- **Runtime (VM):** la VM tiene la SA `synapse-vm-sa@` con `secretmanager.secretAccessor` y scope `cloud-platform`.
- **Secretos** (7, en **Secret Manager**): `DB_PASSWORD`, `JWT_SECRET`, `VAULT_MASTER_KEY`, `GOOGLE_API_KEY`, `GITLAB_PERSONAL_ACCESS_TOKEN`, `MICROSOFT_GRAPH_ACCESS_TOKEN`, `MONGODB_URI`.
- **Config no sensible** → versionada en `.env.base`. En la VM, `scripts/fetch-secrets.sh` regenera el `.env` combinando `.env.base` + secretos (usa el *metadata token* de la VM y la API REST de Secret Manager, sin depender de `gcloud`).

### Pipelines de GitHub Actions

**`.github/workflows/ci.yaml` — Integración continua**

- Dispara en push a `main`, `develop`, `feature/**`, `bugfix/**`, `hotfix/**` y en PRs a `main`/`develop`.
- Matriz de los 14 servicios Java: `./mvnw -B clean verify` con JDK 21 (Temurin) y caché de Maven.
- En fallo, sube los reportes de Surefire/Failsafe como artefactos.

**`.github/workflows/deploy.yaml` — Build & Deploy**

Dispara en **push a `main`** (o manual vía `workflow_dispatch`). Tres jobs:

1. **`build-java`** — 14 servicios Spring Boot. Imagen vía Paketo Buildpacks (`./mvnw -DskipTests spring-boot:build-image`), reetiquetada y `push` a Artifact Registry con tag `${GITHUB_SHA}`.
2. **`build-docker`** — 3 servicios con `Dockerfile`: `sandbox-lifecicle-service`, `rag-service`, `gitlab-mcp`. `docker build` + `push` (mismo tag `${GITHUB_SHA}`).
3. **`deploy`** *(needs: build-java, build-docker)* — empaqueta los archivos de runtime (`compose.yaml`, `.env.base`, `scripts`, `git-local-config-repo`, `infra`) en un `.tgz`, lo copia a la VM por **SSH-IAP** (`gcloud compute scp --tunnel-through-iap`) y ejecuta `scripts/deploy-on-vm.sh` con `REGISTRY`/`TAG`/`REGION`/`APP_DIR`.

Las 17 imágenes se etiquetan con el SHA del commit, de modo que cada deploy es reproducible y trazable.

### Qué hace el deploy en la VM

`scripts/deploy-on-vm.sh` (corre como root vía IAP, en `/opt/synapse`):

1. **Docker login** a Artifact Registry usando el token de la SA de la VM (metadata server).
2. **Regenera `.env`** desde Secret Manager (`fetch-secrets.sh`) y añade `REGISTRY`/`TAG` para la interpolación del compose.
3. `docker compose pull` + `docker compose up -d --remove-orphans` y muestra `docker compose ps`.

> El bootstrap de la VM (instalación de Docker Engine + Compose v2 en Debian 12) lo hace `scripts/vm-startup.sh`, pensado como *startup script* de Compute Engine.

### Flujo de un deploy (resumen)

```
git push origin main
      │
      ▼
GitHub Actions  ── CI (ci.yaml): mvn verify de los 14 servicios Java
      │
      ▼
deploy.yaml
  ├─ build-java   → 14 imágenes (Buildpacks)  ──┐
  ├─ build-docker → 3 imágenes (Dockerfile)   ──┴→ push a Artifact Registry (:${SHA})
  └─ deploy       → scp .tgz a synapse-vm (IAP) → deploy-on-vm.sh
                         │
                         ▼
                   docker login AR · fetch-secrets · compose pull + up
                         │
                         ▼
                   Stack arriba en /opt/synapse  (api-gateway expuesto en :8080)
```

### Bootstrap de bases de datos (one-time)

El esquema de cada `*_db` se materializa por Hibernate (`ddl-auto=update`) en el primer arranque, pero las **bases de datos** deben existir antes. Los scripts SQL están en `deploy/mvp/` (ver `deploy/mvp/README.md`):

```bash
# Conéctate a Cloud SQL (p. ej. vía cloud-sql-proxy) y crea las DBs + esquemas:
psql -h <host> -U flabs -f deploy/mvp/00-create-databases.sql
psql -h <host> -U flabs -d workflow_db -f deploy/mvp/workflow_db.sql
# ... (resto de bases en deploy/mvp/)
```

### Build manual de imágenes (sin CI)

```bash
./scripts/build-images.sh            # todas (Spring vía Buildpacks, Python vía docker build)
./scripts/build-images.sh workflow-service
./scripts/build-images.sh -s         # omite tests (más rápido)
```

### Operación en la VM

```bash
# Acceso (solo IAP, sin IP pública de administración):
gcloud compute ssh --tunnel-through-iap --zone northamerica-south1-a synapse-vm

# En la VM:
cd /opt/synapse
sudo docker compose ps
sudo docker compose logs -f <servicio>
./scripts/fetch-secrets.sh           # regenerar .env desde Secret Manager
```

> **Pendiente antes de producción:** `JWT_SECRET` y `VAULT_MASTER_KEY` siguen siendo placeholders de desarrollo — rotarlos en Secret Manager.

---

## Bases de Datos

Los servicios con estado usan **Cloud SQL** (`synapse-instance`, PostgreSQL 16) en GCP — una base de datos por servicio. El `compose.yaml` **no** levanta un contenedor PostgreSQL; las `*_db` deben crearse antes (ver [Bootstrap de bases de datos](#bootstrap-de-bases-de-datos-one-time)) y Hibernate (`ddl-auto=update`) materializa el esquema al primer arranque.

| Base de datos | Servicio | Motor |
|---|---|---|
| `workflow_db` | workflow-service | PostgreSQL (Cloud SQL) |
| `auth_db` | auth-service | PostgreSQL (Cloud SQL) |
| `admin_db` | admin-service | PostgreSQL (Cloud SQL) |
| `execution_db` | execution-service | PostgreSQL (Cloud SQL) |
| `audit_db` | audit-service | PostgreSQL (Cloud SQL) |
| `tools_db` | tools-execution-service | PostgreSQL (Cloud SQL) |
| `vault_db` | vault-service, compile-service | PostgreSQL (Cloud SQL) |
| `mcp_registry_db` | mcp-registry-service | PostgreSQL (Cloud SQL) |
| `rag_db` | rag-service | **MongoDB Atlas** (GCP) / pgvector (on-prem) |
| — | compile-service | Sin estado (lee `vault_db`) |
| — | authorization-service, ai-firewall, sandbox-lifecicle-service | Sin estado |

> En modo on-premise, el `rag-service` tiene su **propio** `docker-compose.yml` dentro de `rag-service/` con un Postgres+pgvector independiente y un contenedor Ollama. En GCP usa MongoDB Atlas + Vertex AI (`STORAGE_BACKEND=mongodb`).

---

## Observabilidad

| Herramienta | URL | Descripción |
|---|---|---|
| Grafana | http://localhost:3000 | Dashboards (admin/admin por defecto) |
| Prometheus | http://localhost:9090 | Métricas y alertas |
| Alertmanager | http://localhost:9093 | Enrutamiento de alertas |
| Loki | http://localhost:3100 | Agregación de logs |
| Tempo | http://localhost:3200 | Trazas distribuidas (OTLP HTTP :4318 / gRPC :4317) |

Grafana viene pre-aprovisionado con Prometheus, Loki y Tempo como datasources. Los dashboards JSON colocados en `infra/grafana/dashboards/` se cargan automáticamente.

> **En la VM de GCP**, Grafana se sirve detrás de nginx en el sub-path `/grafana` (`http://<IP-VM>/grafana`). Por eso se fijan juntas `OBSERVABILITY_GRAFANA_BASE_URL` y `GRAFANA_SERVE_FROM_SUBPATH=true`: nginx preserva el prefijo `/grafana/`, así que Grafana debe conocer su root URL y servir desde el sub-path o devuelve 404. Los deep-links de observabilidad de `execution-service` usan `OBSERVABILITY_GRAFANA_BASE_URL`.

**Reglas de alertas** (`infra/prometheus/rules/alerts.yml`):

| Alerta | Condición |
|---|---|
| `ServiceDown` | Servicio no responde |
| `HighErrorRate` | Tasa de errores HTTP > 5% |
| `HighP99Latency` | Latencia P99 > 2 s |
| `HighHeapUsage` | Uso de heap JVM > 85% |
| `HighDBConnectionPoolUsage` | Pool de conexiones HikariCP > 80% |

Para notificaciones por Slack o email: editar `infra/alertmanager/alertmanager.yml`.

---

## Estructura del Proyecto

```
.
├── git-local-config-repo/              # Configuración servida por config-server
│   ├── <servicio>.properties           # Configuración dev (puertos, datasources)
│   └── <servicio>-prod.properties      # Configuración prod (server.port=0)
├── spring-cloud-config-server/         # Config server (puerto 8888)
├── naming-server/                      # Registro Eureka (puerto 8761)
├── api-gateway/                        # Spring Cloud Gateway (puerto 8080)
├── auth-service/                       # Emisión de JWT + autenticación (puerto 8600)
├── admin-service/                      # Usuarios, roles, autoridades, departamentos (puerto 8100)
├── workflow-service/                   # Definición de workflows y nodos (puerto 8200)
├── compile-service/                    # Compilación de workflow a ADK (puerto 8700)
├── execution-service/                  # Ejecución de workflows con ADK (puerto 8300)
├── tools-execution-service/            # Proxy de ejecución de código (puerto 8400)
├── sandbox-lifecicle-service/          # Gestión de contenedores Docker sandbox (puerto 8405)
├── rag-service/                        # RAG: MongoDB Atlas+Vertex (GCP) / pgvector+Ollama (puerto 8410)
├── ai-firewall/                        # Guardrail de contenido IA (puerto 8415, interno)
├── vault-service/                      # Secretos cifrados AES-GCM (puerto 8900)
├── audit-service/                      # Registro de auditoría (puerto 8500)
├── authorization-service/              # Autorización por políticas (puerto 8800)
├── mcp-registry-service/               # Registro y proxy de servidores MCP (puerto 8950)
├── infra/
│   ├── prometheus/                     # Configs de scrape + reglas de alertas
│   ├── grafana/                        # Aprovisionamiento de datasources y dashboards
│   ├── loki/                           # Configuración de agregación de logs
│   ├── promtail/                       # Colector de logs de Docker
│   ├── alertmanager/                   # Configuración de enrutamiento de alertas
│   └── tempo/                          # Configuración de trazas distribuidas
├── scripts/
│   ├── fetch-secrets.sh                # Regenera .env: .env.base + Secret Manager (corre en la VM)
│   ├── deploy-on-vm.sh                 # Deploy en synapse-vm: docker login + fetch-secrets + compose up
│   ├── vm-startup.sh                   # Bootstrap de la VM (instala Docker + Compose)
│   ├── build-images.sh                 # Build manual de imágenes (Buildpacks + docker build)
│   └── start.sh                        # Lanza todos los servicios en terminales separadas (dev)
├── deploy/mvp/                         # SQL de bootstrap de las bases de datos en Cloud SQL
├── compose.yaml                        # Stack completo de la plataforma
├── .env.base                           # Config no sensible (versionada)
├── Makefile                            # Comandos de gestión
└── .env.example                        # Plantilla de variables de entorno
```

---

## Pendiente / Roadmap

- [x] Migrar `execution-service` de H2 a PostgreSQL para persistencia duradera en producción
- [x] Integración de `rag-service` con el JWT del gateway (`RagIdentityHeadersGatewayFilter` reescribe las cabeceras `X-User-*` desde el token verificado)
- [x] Pipeline CI/CD con GitHub Actions (CI con `mvn verify` + deploy keyless a GCP vía WIF → Artifact Registry → VM)
- [x] Migrar `rag-service` a MongoDB Atlas + Vertex AI para el MVP en GCP (`STORAGE_BACKEND` conmutable)
- [ ] Añadir `micrometer-registry-prometheus` a cada servicio (habilita `/actuator/prometheus` para métricas)
- [ ] Implementar lógica de negocio de `audit-service` (listeners de eventos, controladores de escritura) — sigue en andamiaje
- [ ] Implementar motor de políticas de `authorization-service` (almacenamiento de reglas y evaluador) — sigue en andamiaje
- [ ] Soporte de `WORKFLOWAGENT_NODE` en execution-service (actualmente devuelve `UnsupportedCompiledNodeAgent`)
- [ ] Rotar `JWT_SECRET` y `VAULT_MASTER_KEY` en Secret Manager (aún son placeholders dev) antes de producción
- [ ] Herramientas de migración de BD (Flyway o Liquibase) en lugar de `ddl-auto: update`
- [ ] Soporte multi-tenant en `rag-service` via columna/campo `scope` en `documents` y `chunks`
