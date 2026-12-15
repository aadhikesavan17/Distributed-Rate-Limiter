# Distributed Rate Limiter Service

A reusable rate limiter built with Spring Boot, using the token bucket algorithm. Add `@RateLimit` to any endpoint to limit it. The bucket state is shared through Redis and updated by an atomic Lua script.

## Tech Stack
- **Backend:** Java 17, Spring Boot (Spring Web, Spring AOP, Spring Data Redis)
- **Database & Caching:** Redis (Atomic Lua Scripting)
- **Testing & Benchmarking:** ApacheBench (`ab`), Postman, `curl`

---

## System Architecture

<p align="center">
  <img width="100%" alt="Token bucket rate limiter with Redis and Lua" src="<img width="1000" height="710" alt="Distributed_rate_limiter" src="https://github.com/user-attachments/assets/40ea7d96-3ed8-45d7-9bfa-0522770410da" />
" />
</p>

### How it works

1. A request hits an endpoint marked with `@RateLimit`. An AOP aspect intercepts it before the controller runs.
2. The aspect identifies the client by the `X-API-KEY` header, or by IP address if there is no key.
3. It calls the chosen strategy, which runs `token_bucket.lua` in Redis. The script refills the bucket based on elapsed time, uses one token if available, and returns `[allowed, remaining, retryAfter]`.
4. If allowed, the controller runs. If not, the API returns `429 Too Many Requests` with a `Retry-After` header.

---

## Design Decisions & Trade-offs

### Algorithm Comparison

| Algorithm | Allows bursts | Memory per client | Used here |
|---|---|---|---|
| Fixed window | Yes, at window edges | Very low | No |
| Sliding window | No | Higher | No |
| Token bucket | Yes, up to capacity | Very low (tokens + last refill time) | **Yes** |

### CAP Theorem

| Feature | Leans toward | Why |
|---|---|---|
| **Limit check** | **CP** | One atomic Lua script updates the bucket, so the count stays exact. |
| **Redis unavailable** | **AP** (default) | `ratelimiter.fail-open=true` lets requests through. Set it to `false` to block them for 5 seconds instead. |

### Trade-offs

| Decision | Benefit | Cost |
|---|---|---|
| **Token bucket** | Allows a short burst, then a steady rate | A client can use all 10 requests at once |
| **Lua script in Redis** | Atomic, with no race conditions | Logic lives inside Redis |
| **Strategy pattern** (`redisTokenBucket` / `inMemoryTokenBucket`) | Switch implementations with one line | The in-memory version is not shared between instances |
| **Annotation + AOP** | Add a limit to any endpoint with one line | Applies only to methods with the annotation |
| **Time sent from the app** (`System.currentTimeMillis()`) | Simple | Clock differences between instances can skew refills |
| **Client ID from API key or IP** | Limits per user when a key is sent | Behind a proxy the IP may be the proxy's address *(verify)* |

### Possible Improvements
- Use Redis `TIME` inside the Lua script to avoid clock differences between instances
- Read `X-Forwarded-For` when running behind a gateway
- Redis Sentinel or Cluster for high availability

---

## Service Ports

| Service | Tech | Port |
|---|---|---|
| Rate Limiter Service | Spring Boot | `8001` |
| Redis | | `6379` |

---

## API Endpoints

- `GET /api/test` — Demo endpoint, `capacity = 5`, `refillRatePerSecond = 0.5`
- `GET /api/shorten-check` — Limit check used by the URL shortener, `capacity = 10`, `refillRatePerSecond = 0.005556` (10 per 30 minutes)

Response headers on every limited call: `X-RateLimit-Limit`, `X-RateLimit-Remaining`. A blocked call also returns `Retry-After`.

Example when blocked (`429`):

```
X-RateLimit-Limit: 10
X-RateLimit-Remaining: 0
Retry-After: 180
```

---

# Local Development Setup

## Prerequisites

- Java 17+ & Maven
- Redis 7.0+ (local installation)

## Installation

### 1. Start Redis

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

### 2. Configure

Edit `src/main/resources/application.properties`:

| Property | Description | Default |
|---|---|---|
| `server.port` | Port for the service | `8001` |
| `spring.data.redis.host` | Redis host | `localhost` |
| `spring.data.redis.port` | Redis port | `6379` |
| `ratelimiter.fail-open` | Allow requests when Redis is down | `true` |

### 3. Run

```bash
mvn spring-boot:run
```

The service will be available at `http://localhost:8001`.

### 4. Test

```bash
# The first 10 calls return 200, then 429 with Retry-After
for i in $(seq 1 12); do
  curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8001/api/shorten-check
done
```
