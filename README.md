# Code Review Orchestrator

Orquestador [A2A](https://a2a-protocol.org) (Agent2Agent) hecho con **Java y Spring Boot**. Recibe un fragmento de código Java, se lo manda **en paralelo** a dos agentes especializados y junta sus hallazgos en una sola respuesta.

Es una prueba de concepto para mostrar el SDK Java de A2A (`a2a-java` 1.5.1.Final) funcionando como **cliente**, hablando con agentes escritos en distintos lenguajes.

| Repo | Rol | Tecnología | Puerto |
|------|-----|-----------|--------|
| `code-review-orchestrator` (este) | Orquestador / cliente A2A | Java + Spring Boot 4.1.2 | 8080 |
| [`quality-review-agent`](https://github.com/yledesma-accenture/quality-review-agent) | Agente de calidad | Java + Spring Boot | 8081 |
| [`security-review-agent`](https://github.com/yledesma-accenture/security-review-agent) | Agente de seguridad | Python | 8083 |

## Cómo funciona

```mermaid
flowchart LR
    C["Cliente<br/>(Bruno / curl)"]
    O["Orquestador<br/>Java + Spring Boot :8080<br/>descubre cada AgentCard"]
    Q["quality-review-agent<br/>Java + Spring Boot :8081"]
    S["security-review-agent<br/>Python :8083"]

    C -- "POST /reviews/all" --> O
    O -- "SendMessage" --> Q
    O -- "SendMessage" --> S
    Q -- "hallazgos" --> O
    S -- "hallazgos" --> O
    O -- "{ status, quality, security }" --> C
```

Los dos pedidos salen a la vez y el orquestador espera ambas respuestas antes de armar el resultado.

- **Descubrimiento por tarjeta**: el orquestador no tiene los agentes "cableados". Lee la `AgentCard` de cada uno (`A2ACardResolver`) y desde ahí sabe a qué URL y con qué transporte hablarle.
- **En paralelo**: las dos revisiones salen a la vez, cada una en un hilo virtual (`CodeReviewOrchestrationService`).
- **Tolerante a fallos**: si un agente está caído, el otro igual responde. El resultado queda en `PARTIAL` y el agente que falló aparece como `FAILED`.

## Requisitos

- Java 21
- Maven (incluido el wrapper `mvnw`)
- Los dos agentes levantados (ver el README de cada repo)

## Cómo correrlo

1. Levantar `quality-review-agent` (puerto 8081).
2. Levantar `security-review-agent` (puerto 8083).
3. Levantar el orquestador:

```powershell
./mvnw spring-boot:run
```

Tests:

```powershell
./mvnw test
```

## Endpoints

Todos son `POST` sobre `http://localhost:8080`.

| Endpoint | Body | Qué hace |
|----------|------|----------|
| `/agents/quality` | – | Devuelve la `AgentCard` del agente de calidad |
| `/agents/security` | – | Devuelve la `AgentCard` del agente de seguridad |
| `/reviews/quality` | `text/plain` (código Java) | Revisión solo de calidad |
| `/reviews/security` | `text/plain` (código Java) | Revisión solo de seguridad |
| `/reviews/all` | `text/plain` (código Java) | Ambas revisiones en paralelo, respuesta JSON |

### Ejemplo

```powershell
curl -X POST http://localhost:8080/reviews/all `
  -H "Content-Type: text/plain" `
  --data-binary 'public class Demo { public void run() { System.out.println("hola"); try { statement.executeQuery("SELECT * FROM users WHERE name = ''" + input + "''"); } catch (Exception e) { e.printStackTrace(); } } }'
```

Respuesta con los dos agentes funcionando:

```json
{
  "status": "COMPLETED",
  "quality":  { "agentName": "QualityAgent",  "status": "COMPLETED", "findings": "..." },
  "security": { "agentName": "SecurityAgent", "status": "COMPLETED", "findings": "..." }
}
```

Si el agente de seguridad está apagado, el orquestador igual responde:

```json
{
  "status": "PARTIAL",
  "quality":  { "agentName": "QualityAgent",  "status": "COMPLETED", "findings": "..." },
  "security": { "agentName": "SecurityAgent", "status": "FAILED",    "findings": "No se pudo completar el análisis de seguridad." }
}
```


## Configuración

`src/main/resources/application.properties`:

```properties
server.port=8080

agents.quality.servlet.url=http://localhost:8081
agents.quality.servlet.context-path=/.well-known/agent-card.json

agents.security.servlet.url=http://localhost:8083
agents.security.servlet.context-path=/a2a/card
```

Cada agente publica su `AgentCard` en una ruta distinta, por eso hay un `context-path` por agente: el agente de calidad usa la ruta estándar (`/.well-known/agent-card.json`) y el de seguridad la publica en `/a2a/card`.

## Notas sobre el cliente

- `QualityAgentClient` y `SecurityAgentClient` usan `A2ACardResolver` para descubrir al agente y `Client.builder(card)` con transporte JSON-RPC para enviarle el mensaje.

## Colección de Bruno

La carpeta [`bruno/`](bruno/) trae una colección lista para probar todo desde [Bruno](https://www.usebruno.com):

1. Abrir Bruno → *Open Collection* → elegir la carpeta `bruno/`.
2. Con los tres servicios levantados, ejecutar `Review all`.

Incluye un request por endpoint (`Agents quality`, `Agents security`, `Reviews quality`, `Reviews security`, `Review all`).

## Stack

- Java 21 + Spring Boot 4.1.2
- `org.a2aproject.sdk:a2a-java-sdk-client` 1.5.1.Final
- Protocolo A2A 1.0
