# Distributed Tic Tac Toe — Microservices

A distributed Tic Tac Toe system where the game is played **automatically by the
microservices** while a browser UI shows the match unfold in real time.

The system has three parts:

| Component | Module | Port | Responsibility |
|-----------|--------|------|----------------|
| **Game Engine Service** | `game-engine-service` | `8081` | Authoritative game rules: board state, move validation, outcome detection. |
| **Game Session Service** | `game-session-service` | `8082` | Creates sessions, auto-generates moves for both players, forwards them to the engine, and streams progress. Also serves the UI. |
| **UI** | served by the session service | `8082/` | 3×3 board, *Start Simulation* button, live updates, move history, error display. |

```
   Browser UI  ──POST /sessions──▶  ┌───────────────────────┐  ──POST /games──────▶  ┌────────────────────┐
   (index.html) ◀──SSE stream────   │  Game Session Service │  ──POST /../move───▶   │ Game Engine Service│
                                    │        :8082          │  ◀──game state──────   │       :8081        │
                                    └───────────────────────┘                        └────────────────────┘
```

The engine is deliberately unaware of "sessions" or automation — it only knows the
rules. The session service is the orchestrator that drives an automated match by
repeatedly asking a move strategy for a cell and forwarding it to the engine.

---

## Tech stack

- **Java 21**, **Spring Boot 3.4**, Maven (multi-module)
- Inter-service calls via Spring `RestClient`
- In-memory state (`ConcurrentHashMap`) in both services
- Real-time UI updates via **Server-Sent Events (SSE)**
- Vanilla HTML/CSS/JS UI (no build step)
- Tests with JUnit 5, Spring MVC Test, AssertJ

---

## Prerequisites

- **JDK 21** (`java -version` should report 21). The build targets Java 21.
- No local Maven required — a Maven wrapper (`mvnw` / `mvnw.cmd`) is included.
  On first run it downloads Maven 3.9.11 automatically.

> On Windows use `mvnw.cmd`; on macOS/Linux/Git Bash use `./mvnw`.

---

## Build & test

From the project root:

```bash
# Compile everything and run all tests (engine + session, incl. the end-to-end test)
./mvnw clean verify
```

To build the runnable jars without running tests:

```bash
./mvnw -DskipTests clean package
```

---

## Run

Open **two terminals** (start the engine first).

**1) Game Engine Service (port 8081)**

```bash
./mvnw -pl game-engine-service spring-boot:run
# or, after packaging:
java -jar game-engine-service/target/game-engine-service-1.0.0-boot.jar
```

**2) Game Session Service + UI (port 8082)**

```bash
./mvnw -pl game-session-service spring-boot:run
# or, after packaging:
java -jar game-session-service/target/game-session-service-1.0.0.jar
```

Then open the UI:

> **http://localhost:8082/**

Click **Start Simulation** and watch the two services play a game against each
other. The board animates as moves arrive over SSE, the status shows whose turn it
is and the final result, and the move history logs every move. If the engine is
down, the UI shows a clear error.

> **Note on the engine jar name:** the engine module produces two jars — the plain
> `game-engine-service-1.0.0.jar` (a normal library, reused by the end-to-end test)
> and the executable `game-engine-service-1.0.0-boot.jar`. Run the `-boot` one.

### Configuration

| Property | Service | Default | Meaning |
|----------|---------|---------|---------|
| `server.port` | both | `8081` / `8082` | HTTP port |
| `engine.base-url` | session | `http://localhost:8081` | Where to reach the engine |
| `session.simulation.move-delay-ms` | session | `700` | Pause between moves so the game visibly plays out. Set to `0` for instant games. |

Override at runtime, e.g.:

```bash
java -jar game-session-service/target/game-session-service-1.0.0.jar \
  --engine.base-url=http://localhost:9090 --session.simulation.move-delay-ms=300
```

---

## API reference

### Game Engine Service (`:8081`)

**Create / initialize a game** — body is optional; supply a `gameId` to control it.

```bash
curl -X POST http://localhost:8081/games -H 'Content-Type: application/json' \
  -d '{"gameId":"demo"}'
# 201 Created
# {"gameId":"demo","status":"IN_PROGRESS","winner":null,"nextTurn":"X","board":["","","","","","","","",""],"moveCount":0}
```

**Make a move**

```bash
curl -X POST http://localhost:8081/games/demo/move -H 'Content-Type: application/json' \
  -d '{"symbol":"X","position":4}'
# 200 OK — returns the updated game state
```

**Get game state**

```bash
curl http://localhost:8081/games/demo
```

Board cells are indexed `0..8` (row-major):

```
 0 | 1 | 2
 3 | 4 | 5
 6 | 7 | 8
```

### Game Session Service (`:8082`)

**Create a session** (also creates the backing game in the engine)

```bash
curl -X POST http://localhost:8082/sessions
# 201 Created — returns the session with an empty board
```

**Simulate** (runs asynchronously; follow along on the SSE stream)

```bash
curl -X POST http://localhost:8082/sessions/{sessionId}/simulate
# 202 Accepted
```

**Get session** (game state + move history)

```bash
curl http://localhost:8082/sessions/{sessionId}
```

**Live event stream** (Server-Sent Events)

```bash
curl -N http://localhost:8082/sessions/{sessionId}/events
# event: state      -> full session snapshot after each move (and on connect)
# event: completed  -> final snapshot; stream then closes
# event: failed     -> simulation error (e.g. engine communication failure)
```

### Error handling

All errors are returned as RFC 7807 `application/problem+json`:

| Situation | Status | Where |
|-----------|--------|-------|
| Unknown game / session | `404 Not Found` | both |
| Invalid move (occupied cell, wrong turn, game finished) | `409 Conflict` | engine |
| Malformed / out-of-range move payload | `400 Bad Request` | engine |
| Duplicate game id | `409 Conflict` | engine |
| Simulating an already running/finished session | `409 Conflict` | session |
| Engine unreachable / errored | `502 Bad Gateway` | session |

Example:

```json
{ "type": "about:blank", "title": "Invalid move", "status": 409,
  "detail": "Cell 4 is already taken by X", "instance": "/games/demo/move" }
```

---

## How the automated game works

1. The session service creates a session and a matching game in the engine.
2. On **simulate**, a background thread loops until the engine reports a terminal
   status:
   - ask the **move strategy** for a cell for the player whose turn it is (as
     reported by the engine),
   - `POST` the move to the engine,
   - mirror the returned state into the session and append to the move history,
   - publish a `state` event to any SSE subscribers,
   - pause `move-delay-ms` so the UI can animate.
3. On completion it publishes a `completed` event and closes the streams.

**Move strategy** (`RuleBasedMoveStrategy`) is a light rule-based player with some
randomness so games vary: *win if possible → block the opponent → take the center →
otherwise a random free corner/cell*. It implements a `MoveStrategy` interface, so
swapping in a different algorithm (pure random, minimax, …) is a one-class change.

---

## Testing

```bash
./mvnw test
```

What's covered:

- **Engine domain** (`GameTest`) — win detection for rows/columns/diagonals, draw,
  turn alternation, and every illegal-move case.
- **Engine web layer** (`GameControllerTest`) — the REST contract and all error
  responses (404 / 400 / 409).
- **Move strategy** (`RuleBasedMoveStrategyTest`) — win/block/center/corner logic
  with a seeded RNG.
- **Simulation orchestration** (`GameSimulatorTest`) — drives a session to a
  terminal state against a fake engine backed by the *real* engine rules.
- **Full end-to-end** (`EndToEndSimulationTest`) — boots the **real engine** and the
  **real session service** as two independent HTTP servers on random ports, wires
  the session service to the engine, and plays a complete automated game:
  `create session → simulate → outcome`, asserting a coherent result, alternating
  moves, and the 404/409 error contracts.

---

## Design decisions & trade-offs

- **Authoritative engine, orchestrating session.** All rules live in one place (the
  engine); the session service never decides legality, it only proposes moves. This
  keeps the two services genuinely decoupled and makes the engine reusable.
- **`sessionId == gameId`.** Simplifies correlation between the services. In a larger
  system these would likely be distinct with an explicit mapping.
- **In-memory storage.** Per the assignment. State is lost on restart — see below.
- **Concurrency.** Board mutation is `synchronized` inside `Game`, stores are
  `ConcurrentHashMap`, and a session can only be simulated once (guarded by an atomic
  state transition returning `409` on a second attempt).
- **SSE over WebSockets.** The updates are one-directional (server → UI), which is
  exactly what SSE is for — no extra protocol or dependency.
- **Cross-module end-to-end test.** The engine is packaged so its plain jar remains a
  usable library (executable jar gets the `-boot` classifier), letting the session
  module boot a real engine in its test for a true integration check.

## Possible improvements

- **Persistence & recovery** — back the repositories with a database (e.g. H2/JPA or
  Redis) so state survives restarts.
- **Service discovery / gateway** — front both services with Spring Cloud Gateway
  and/or Eureka instead of a hard-coded `engine.`.
- **Resilience** — retries, timeouts and a circuit breaker (Resilience4j) around the
  engine client.
- **Smarter/selectable strategies** — expose the strategy (random, rule-based,
  minimax) as a request option; make the engine enforce nothing about *who* plays.
- **Observability** — Actuator health/metrics, structured tracing across the two hops.
- **Session cleanup** — evict finished sessions after a TTL to bound memory.
```
