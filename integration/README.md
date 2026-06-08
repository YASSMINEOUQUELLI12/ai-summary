# Intégration dans QualiGEDMaster

## 1. Module Maven parent

Dans le `pom.xml` racine :

```xml
<module>ai-summary-service</module>
```

## 2. Docker Compose (extrait)

```yaml
ai-summary-service:
  build:
    context: .
    dockerfile: ai-summary-service/Dockerfile
  ports:
    - "8089:8089"
  environment:
    OLLAMA_BASE_URL: http://host.docker.internal:11434
    OLLAMA_MODEL: llama3.2:1b
    AI_SUMMARY_MAX_PDF_PAGES: "12"
    AI_SUMMARY_MAX_CHARS: "10000"
    AI_SUMMARY_READ_TIMEOUT: "180"
    AI_SUMMARY_PING_TIMEOUT: "20"
  extra_hosts:
    - "host.docker.internal:host-gateway"
  healthcheck:
    test: ["CMD-SHELL", "bash -c 'echo > /dev/tcp/127.0.0.1/8089'"]
    interval: 10s
    timeout: 5s
    retries: 18
    start_period: 120s
```

Ajouter aussi sur `api-gateway` :

```yaml
GATEWAY_URI_AI_SUMMARY: http://ai-summary-service:8089
depends_on:
  ai-summary-service:
    condition: service_healthy
```

## 3. API Gateway

`application.yml` :

```yaml
gateway:
  uri:
    ai-summary: ${GATEWAY_URI_AI_SUMMARY:http://localhost:8089}
```

`GatewayConfig.java` :

```java
.route("ai-summary-service", r -> r
    .path("/api/ai-summary/**")
    .filters(f -> f
        .stripPrefix(1)
        .filter(jwtAuthenticationFilter.apply(new JwtAuthenticationFilter.Config())))
    .uri(gatewayUri.getAiSummary()))
```

## 4. Frontend Angular

- Copier `frontend/ai-summary.service.ts` → `src/app/services/`
- Copier `frontend/ai-summary/` → `src/app/ai-summary/` (page optionnelle)
- Proxy dev : voir `integration/proxy.conf.js` (`/api/ai-summary` → `localhost:8089`)
- Intégration active dans `documents.component.ts/html/css` (section « Résumé IA »)
