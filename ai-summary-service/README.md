# AI Summary Service

Microservice indépendant : extraction de la **structure** PDF (titres / intertitres via signets ou taille de police) + résumé IA **uniquement sur les titres** via Ollama.

## API

`POST /ai-summary/summarize` — `multipart/form-data`, champ `file` (PDF)

Réponse :

```json
{
  "success": true,
  "summary": "Résumé généré par l'IA"
}
```

Via la gateway : `POST /api/ai-summary/summarize` (JWT requis).

## Prérequis

1. [Ollama](https://ollama.com/) installé et démarré
2. Modèle : `ollama pull llama3`

## Démarrage local

```bash
mvn -f ai-summary-service/pom.xml spring-boot:run
```

Port **8089**.

Variables utiles :

- `OLLAMA_BASE_URL` (défaut `http://localhost:11434`)
- `OLLAMA_MODEL` (défaut `llama3`)

## Docker

```bash
docker compose up -d ai-summary-service
```

Le conteneur utilise `host.docker.internal:11434` pour joindre Ollama sur la machine hôte.

Sur Windows, si Ollama n'est pas joignable depuis Docker :

```powershell
# Variables système (redémarrer Ollama après)
OLLAMA_HOST=0.0.0.0
```

## Logs de débogage (pipeline)

Chaque requête affiche dans les logs :

1. `STEP 1/4` — extraction PDF (PDFBox)
2. `STEP 2a/4` — ping Ollama (`GET /api/tags`, 8 s max)
3. `STEP 3/4` — génération (`POST /api/generate`, jusqu'à 180 s)
4. `STEP 4/4` — réponse JSON au frontend

```bash
docker logs -f qualigedmaster-plateforme-project-ai-summary-service-1
```

Si le flux reste bloqué sur **STEP 3/4**, Ollama calcule encore (normal sur CPU, 1–3 min).
Si bloqué sur **STEP 2a/4**, Ollama est injoignable depuis le conteneur.
