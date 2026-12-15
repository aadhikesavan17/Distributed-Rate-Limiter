# URL Shortener Application

A fast URL shortening service built with Spring Boot and Redis, with a React frontend. It creates short links, redirects them, and supports editing, deleting and tagging.

## Tech Stack
- **Backend:** Java 17, Spring Boot (Spring Web, Spring Data Redis)
- **Frontend:** React, Vite
- **Database & Caching:** Redis
- **Testing & Benchmarking:** Postman, `curl`, ApacheBench (`ab`)

---

## System Architecture

```mermaid
flowchart LR
    Client["React Frontend :5173"] -->|HTTP| API["Spring Boot API :8080"]
    API -->|"store / lookup short ID"| Redis[("Redis :6379")]
    API -.->|"rate limit check (verify)"| Redis
```

---

## Design Decisions & Trade-offs

### CAP Theorem

| Feature | Leans toward | Why |
|---|---|---|
| **Redirect (GET short URL)** | **AP** | Reads are the hot path. Serving straight from Redis keeps redirects fast and available. |
| **Create / edit / delete** | **CP** *(verify)* | A short ID must map to exactly one URL, so writes go to a single source of truth in Redis. |

> **Note:** Redis runs as a single node here, so there is no partition between replicas. CAP describes how the system would behave once it is replicated.

### Trade-offs

| Decision | Benefit | Cost |
|---|---|---|
| **Redis as the only datastore** | Very low latency and a simple setup | Data lives in memory. Persistence (RDB/AOF) must be configured or data can be lost on restart |
| **Short ID generation** *(verify method)* | Short, shareable links | Possible collisions, which must be checked or retried |
| **Per-IP rate limiting** *(verify)* | Protects the API from abuse | Users behind a shared IP (office, campus) share one limit |
| **Expiry (TTL) on links** *(verify)* | Old links clean themselves up | Expired links return 404 and can't be recovered |
| **Spring Boot** | Mature ecosystem, easy to extend | Heavier startup and memory use than lightweight runtimes |

### Possible Improvements
- Redis persistence, or MySQL as a durable store behind the cache
- Click analytics per link
- Custom aliases and link expiry options
- Docker Compose for one-command setup

---

## Service Ports

| Service | Tech | Port |
|---|---|---|
| Frontend | React + Vite | `5173` |
| API Server | Spring Boot | `8080` |
| Redis | | `6379` |

---

## API Endpoints

- `POST /api/v1` — Shorten a URL
- `GET /api/v1/{shortId}` — Get original URL by short ID
- `PUT /api/v1/{shortId}` — Edit a shortened URL
- `DELETE /api/v1/{shortId}` — Delete a shortened URL
- `POST /api/v1/addTag` — Add a tag to a URL

---

# Local Development Setup

## Prerequisites

- Java 17+ & Maven
- Node.js 18+ & npm
- Redis (local installation)

## Installation

### 1. Install and start Redis

```bash
# macOS
brew install redis
brew services start redis

# Ubuntu / Debian
sudo apt install redis-server
sudo systemctl start redis

# OR run it directly
redis-server
```

### 2. Set up environment variables

Edit `src/main/resources/application.properties` if needed (defaults should work for local Redis):

| Property | Description | Default |
|---|---|---|
| `server.port` | Port for the API server | `8080` |
| `spring.data.redis.host` | Redis host | `localhost` |
| `spring.data.redis.port` | Redis port | `6379` |
| `spring.data.redis.password` | Redis password (leave empty for local Redis without a password) | *(empty)* |

### 3. Run the backend

```bash
mvn spring-boot:run
```

### 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

The API will be available at `http://localhost:8080`, and the frontend at `http://localhost:5173`.
