# Online Rental Service

Requires Java 25, Maven, Node.js 22.12+ and Docker (or an existing MySQL database).
Run all commands from the repository root.

## Setup

```sh
npm install
docker compose up -d mysql
```

## Backend

```sh
npm run dev:backend
```

Starts the Spring Boot API on http://localhost:8080. Database settings can be
overridden with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.

## Frontend

In a separate terminal:

```sh
npm run dev:frontend
```

Open http://127.0.0.1:5173. Vite reloads frontend edits and proxies `/api` requests
to the backend on port 8080. If the backend uses another port, set `BACKEND_URL`:

```sh
BACKEND_URL=http://127.0.0.1:9090 npm run dev:frontend
```

The console includes all 14 API endpoints. Create a user and an item first, then
use their returned IDs to create a rental. Requests modify real database records.

## Checks and packaging

```sh
npm run test:backend
npm run build:backend
```

Maven includes `frontend/` in the Spring Boot application, so the packaged app
also serves the test website at `/` without Vite.
