# Petstore Sync

[![CI](https://github.com/basalt79/petstore-sync/actions/workflows/ci.yml/badge.svg)](https://github.com/basalt79/petstore-sync/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-26-blue?logo=openjdk)
![Javalin](https://img.shields.io/badge/Javalin-7.2.2-purple)
![MongoDB](https://img.shields.io/badge/MongoDB-Atlas-green?logo=mongodb)
![License](https://img.shields.io/badge/license-MIT-blue)

A complete, production-style implementation of the [Swagger Petstore 3](https://petstore3.swagger.io/) REST API built with **Javalin 7** on **JDK 26**, backed by **MongoDB Atlas**, and documented via **code-first OpenAPI** — no async, no framework magic, just clean synchronous Java.

---

## What's inside

### Javalin 7 — synchronous, explicit routing

Javalin 7 moved to a configuration-first model where all routes, middleware, and plugins are declared upfront inside a single `create()` block. Every handler is a named method — no anonymous lambdas — which keeps the code navigable and makes the OpenAPI annotation processor work cleanly.

```java
Javalin.create(config -> {
    config.registerPlugin(new OpenApiPlugin(...));
    config.registerPlugin(new SwaggerPlugin());
    config.routes.before(new ApiKeyFilter(apiKey));
    petController.register(config.routes);
})
```

The entire server is synchronous. No `CompletableFuture`, no reactive streams — just straightforward request/response code that's easy to read, debug, and reason about.

---

### Code-first OpenAPI — annotations drive the spec

The OpenAPI spec is **generated at compile time** by an annotation processor. There is no hand-maintained JSON or YAML file. The spec is always in sync with the code because it is derived from the code.

Each handler method carries `@OpenApi` metadata:

```java
@OpenApi(
    path = "/api/v3/pet", methods = {HttpMethod.POST},
    operationId = "addPet", summary = "Add a new pet to the store", tags = {"pet"},
    requestBody = @OpenApiRequestBody(required = true, content = @OpenApiContent(from = Pet.class)),
    responses = {
        @OpenApiResponse(status = "200", content = @OpenApiContent(from = Pet.class)),
        @OpenApiResponse(status = "401", description = "Missing or invalid API key")
    }
)
void addPet(Context ctx) {
    ctx.status(200).json(service.addPet(ctx.bodyAsClass(Pet.class)));
}
```

At `mvn compile`, `openapi-annotation-processor` scans all `@OpenApi` annotations and writes the complete OpenAPI 3.0 document into the JAR as a classpath resource. At runtime, `OpenApiPlugin` serves it at `/openapi` and `SwaggerPlugin` serves a full interactive UI at `/swagger` — no CDN, no external dependencies, bundled in the JAR.

| Endpoint | Description |
|----------|-------------|
| `GET /swagger` | Interactive Swagger UI |
| `GET /openapi` | Raw OpenAPI 3.0 JSON |

---

### MongoDB Atlas — sync driver, clean document mapping

The app uses the official **synchronous** MongoDB Java driver (`mongodb-driver-sync`). Every document operation is a straightforward method call, no callbacks or reactive operators.

Each domain collection has its own repository. Document ↔ POJO conversion goes through Jackson:

```
POJO → mapper.writeValueAsString() → Document.parse() → MongoDB
MongoDB → doc.remove("_id") → doc.toJson(RELAXED) → mapper.readValue() → POJO
```

The MongoDB `_id` (ObjectId) is the internal identifier and is never exposed in API responses. The spec's `id` (Long) is a separate indexed field. If the client omits it, the service auto-generates one:

```java
if (pet.getId() == null) {
    pet.setId(ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
}
```

Photos are stored as base64 directly in the pet document — no external blob storage, no URLs.

---

### Layered architecture — one package per domain

```
Controller  →  Service  →  Repository
(HTTP)         (logic)      (MongoDB)
```

Three domains — `pet`, `store`, `user` — each fully self-contained with its own controller, service, repository, and models. No cross-domain dependencies.

```
src/main/java/com/petstore/
├── config/         MongoConfig, ApiKeyFilter
├── pet/            PetController, PetService, PetRepository, model/
├── store/          StoreController, StoreService, StoreRepository, model/
├── user/           UserController, UserService, UserRepository, model/
└── common/         ApiResponse
```

---

### Integration tests — real MongoDB, no mocks

Tests use **Testcontainers 2.0.5** to spin up a real MongoDB 7.0 container. No mocks, no in-memory fakes — the test hits the same code path as production.

```java
@Testcontainers
abstract class BaseIntegrationTest {
    @Container
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7.0");

    @BeforeEach void setUp() {
        // fresh MongoConfig + Javalin on random port for every test
    }
}
```

Testcontainers 2.x works with Docker 29 (API v1.52) out of the box — no version negotiation workarounds needed.

**17 integration tests** covering all three domains, happy paths, 404s, and 401s.

---

### API key authentication

A Javalin `before` handler checks every request. Protected endpoints require either:
- `?api_key=<key>` query parameter, or
- `X-API-KEY: <key>` header

Rejections throw an `HttpResponseException(401)` which halts the handler chain immediately. The Swagger UI, OpenAPI spec, and static assets are excluded from auth.

---

## Quick start

```bash
# 1. Build
mvn clean package -DskipTests

# 2. Set environment
export MONGO_URI="mongodb+srv://user:pass@cluster.mongodb.net/"
export API_KEY="special-key"

# 3. Run
java -jar target/petstore-sync-1.0-SNAPSHOT-jar-with-dependencies.jar
```

Open **http://localhost:7070/swagger** — click Authorize, enter your API key, and start calling endpoints.

---

## Stack

| | |
|--|--|
| Language | Java 26 |
| Framework | Javalin 7.2.2 |
| Database | MongoDB Atlas (`mongodb-driver-sync` 5.5.1) |
| JSON | Jackson 2.19.0 |
| API docs | `javalin-openapi-plugin` 7.2.2 + `javalin-swagger-plugin` 7.2.2 |
| Tests | JUnit 5.12.2 + Testcontainers 2.0.5 |
| Build | Maven 3.8.5 |

> For development notes, architectural decisions, and Claude Code instructions see [`CLAUDE.md`](CLAUDE.md).
