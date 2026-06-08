# QualiGED AI Summary

Microservice de résumé IA pour PDF : extraction de la structure (titres) + génération via Ollama.

## Contenu du dépôt

| Dossier | Description |
|---------|-------------|
| `ai-summary-service/` | Backend Spring Boot (port 8089) |
| `frontend/` | Service Angular + composant page upload (optionnel) |
| `integration/` | Exemples proxy, Docker et gateway QualiGED |

## API

`POST /ai-summary/summarize` — `multipart/form-data`, champ `file` (PDF)

Via la gateway QualiGED : `POST /api/ai-summary/summarize` (JWT requis).

## Prérequis

1. [Ollama](https://ollama.com/) installé et démarré
2. Modèle : `ollama pull llama3.2:1b` (ou `llama3`)

## Démarrage local (backend seul)

```bash
cd ai-summary-service
mvn spring-boot:run
```

Variables utiles : `OLLAMA_BASE_URL`, `OLLAMA_MODEL`, `AI_SUMMARY_PING_TIMEOUT`, `AI_SUMMARY_READ_TIMEOUT`.

## Docker (standalone)

```bash
docker compose -f integration/docker-compose.standalone.yml up --build
```

## Intégration QualiGED

Voir `integration/README.md` pour le wiring gateway, `docker-compose.yml` parent et la section Documents du frontend.
