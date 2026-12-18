# ChatFlow Server

A WebSocket chat server built with Java 11 and Spring Boot. Clients connect to a chat room, send JSON messages, and get back a validated acknowledgment stamped with the server's time.

It was load-tested from AWS EC2 with **500,000 messages over 96 concurrent connections**, holding about **1,700 messages/sec at 56 ms p95 latency**. The load-testing client and full results are in [chatflow-client](https://github.com/Hemantkumaar/chatflow-client).

## How it works

```
Client ──ws://host:8080/chat/{roomId}──▶ ChatWebSocketHandler
                                            │ 1. parse JSON (Jackson)
                                            │ 2. validate fields
                                            │ 3. reply: success + server timestamp, or error
                                            ▼
                                     sessions: ConcurrentHashMap
```

- **`ChatWebSocketHandler`** handles each message: parses it, validates it, and replies on the same connection.
- **`WebSocketConfig`** registers the handler at `/chat/{roomId}`.
- **`HealthController`** serves `GET /health` for uptime checks.
- Open sessions are tracked in a thread-safe `ConcurrentHashMap`, so many connections can be served at once.

## Message format

Request:

```json
{
  "userId": "4821",
  "username": "user4821",
  "message": "Hello everyone!",
  "timestamp": "2025-10-06T07:03:13.442Z",
  "messageType": "TEXT"
}
```

Validation rules:

| Field | Rule |
| --- | --- |
| `userId` | Number from 1 to 100,000 |
| `username` | 3–20 letters or digits |
| `message` | 1–500 characters |
| `timestamp` | ISO-8601 |
| `messageType` | `TEXT`, `JOIN` or `LEAVE` |

Success response:

```json
{
  "status": "success",
  "serverTimestamp": "2025-10-06T07:03:13.470Z",
  "originalMessage": { "...": "..." }
}
```

An invalid message gets `{"status": "error", "error": "<reason>"}` instead.

## Performance

Measured with [chatflow-client](https://github.com/Hemantkumaar/chatflow-client) against this server on AWS EC2:

| Metric | Result |
| --- | --- |
| Messages | 500,000 |
| Concurrent connections | 96 (32 warm-up + 64 main) across 20 rooms |
| Sustained throughput | ~1,700 msg/sec (10-second windows) |
| Average throughput, whole run | ~1,500 msg/sec |
| Latency p50 / p95 / p99 | 35 / 56 / 79 ms |

## Run it

Requires Java 11+ and Maven.

```bash
mvn clean package
java -jar target/chatflow-server-1.0.0.jar
```

- WebSocket: `ws://localhost:8080/chat/{roomId}`
- Health: `http://localhost:8080/health`

## Next steps

- Broadcast each message to everyone in the same room. Right now the server acknowledges each message to its sender only.
- Replace `System.out` logging with a logger so it doesn't slow down high-volume runs.
- Add a message queue (such as RabbitMQ or SQS) between the server and consumers so messages survive restarts.
