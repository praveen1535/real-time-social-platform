# 🔗 Connect — Real-Time Social Platform

A small, complete social platform built by **Praveen Bandi**: register/login, search and
follow people, chat in real time over WebSockets, and get live notifications — all in
**one deployable Spring Boot service** that also serves the React UI. No microservices,
no Kafka, no Kubernetes: just clean layers you can explain end to end.

## Features
- 🔐 Register / login with BCrypt-hashed passwords and JWT (HMAC-SHA256, hand-written — no JWT library)
- 👥 Search users, view profiles, follow / unfollow, follower & following counts, edit your bio
- 💬 Real-time 1-to-1 chat over STOMP WebSockets (messages also persisted for history)
- 🔔 Live notifications for new followers and new messages, with unread badge
- 🌱 Seeded demo users so it works the second it starts

## Demo credentials
| Email | Username | Password |
|---|---|---|
| praveen@demo.com | praveen | `Demo@123` |
| priya@demo.com | priya | `Demo@123` |
| rahul@demo.com | rahul | `Demo@123` |
| ananya@demo.com | ananya | `Demo@123` |

Tip: open the app in two browser windows, log in as Praveen in one and Priya in the
other, and watch messages/notifications arrive instantly.

## Stack
- **Backend:** Java 21, Spring Boot 3.3 (Web, Data JPA, Security, WebSocket, Validation), Maven
- **Frontend:** React 18 + Vite (plain JavaScript, hand-written CSS, `@stomp/stompjs`)
- **Database:** H2 in-memory by default; PostgreSQL via environment variables
- **Deploy:** multi-stage Dockerfile (Node build → Maven build → JRE runtime), Render-ready

## Architecture
```
Browser (React SPA, served from the jar's static/)
   │  REST  /api/**            Authorization: Bearer <JWT>
   │  STOMP /ws (WebSocket)    JWT in CONNECT headers
   ▼
Spring Boot (single service)
   controller/  → REST endpoints + @MessageMapping("/chat.send")
   service/     → business logic (users, messages, notifications)
   security/    → JwtService (HMAC-SHA256) + JwtAuthFilter
   repository/  → Spring Data JPA interfaces
   model/       → User, Follow, Message, Notification entities
   dto/         → record DTOs (entities/passwords never leave the server)
   ▼
Database (H2 locally, PostgreSQL in production)
```

## How real-time messaging works
1. On login the React app opens a STOMP connection to `/ws`, sending the JWT in the
   CONNECT headers. A server-side `ChannelInterceptor` validates the JWT and attaches
   the username as the session's Principal.
2. The client subscribes to its **private queues**: `/user/queue/messages` and
   `/user/queue/notifications`. Spring routes `/user/...` destinations only to that
   user's sessions — that is what makes chat private.
3. Sending a chat message publishes to `/app/chat.send`. The server **persists it
   first**, then pushes it with `convertAndSendToUser(receiver, "/queue/messages", dto)`
   (and echoes to the sender's other tabs), and creates + pushes a notification.
4. Follow events (REST) create a notification the same way and push it live if the
   user is online. If a user is offline, everything is in the database and loads on
   next login — WebSockets are only the live-delivery layer.

## Run locally
Prerequisites: Java 21, Maven, Node 20+.

```bash
# 1) Build the frontend into Spring Boot's static folder
cd frontend && npm install && npm run build && cd ..

# 2) Run the backend (serves API + UI on http://localhost:8080)
mvn spring-boot:run
```

Frontend-only dev mode (hot reload, proxies `/api` and `/ws` to :8080):
```bash
cd frontend && npm run dev   # http://localhost:5173, with backend running separately
```

Tests: `mvn test` (JWT unit test + full register→login→follow→message integration test).

## API
| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | `{name, username, email, password}` → `{token, user}` |
| POST | `/api/auth/login` | `{email, password}` (email or username) → `{token, user}` |
| GET | `/api/auth/me` | Current user profile |
| GET | `/api/users/search?q=` | Search by name/username (excludes self, includes `following` + counts) |
| GET | `/api/users/{username}` | Profile |
| PUT | `/api/users/me` | Update `{name, bio}` |
| POST / DELETE | `/api/users/{username}/follow` | Follow / unfollow |
| GET | `/api/users/{username}/followers` · `/following` | Lists |
| GET | `/api/conversations` | People you've messaged, with last message + unread count |
| GET | `/api/messages/{username}` | Chat history (marks received as read) |
| POST | `/api/messages` | `{receiverUsername, content}` (also pushed live) |
| GET | `/api/notifications` | Your notifications, newest first |
| PATCH | `/api/notifications/read-all` | Mark all read |
| GET | `/api/health` | Health check (public) |
| WS | `/ws` → `/app/chat.send`, subscribe `/user/queue/messages`, `/user/queue/notifications` | Real-time chat |

All `/api/**` except `/api/auth/**` and `/api/health` need `Authorization: Bearer <JWT>`.

## PostgreSQL (optional, for persistent data)
By default the app uses an in-memory H2 database (demo data re-seeds on restart).
For PostgreSQL set:
```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://<host>:5432/<dbname>
SPRING_DATASOURCE_USERNAME=<user>
SPRING_DATASOURCE_PASSWORD=<password>
JWT_SECRET=<a-long-random-secret>
PORT=8080   # optional, defaults to 8080
```
Hibernate creates/updates the schema (`JPA_DDL_AUTO=update` by default).

## Deploy on Render (free)
1. Push this repo to GitHub.
2. On [render.com](https://render.com): **New → Blueprint**, pick the repo — `render.yaml`
   defines a free Docker web service named `real-time-social-platform` with health
   check `/api/health` and a generated `JWT_SECRET`. (Or **New → Web Service**, runtime
   **Docker**, same settings manually.)
3. Deploy. The Dockerfile builds the React app, copies it into the jar's `static/`,
   and runs one container — the live URL serves both UI and API, WebSockets included.
4. Note: free tier sleeps when idle (first load is slow) and H2 data resets on restart.
   Attach a free PostgreSQL database and set the env vars above to persist data.

## Interview talking points
- **Why one service?** The whole feature set fits one deployable; splitting into
  microservices would add network/ops complexity with no benefit at this scale.
- **JWT by hand:** a JWT is `header.payload.signature`, Base64Url-encoded, signed with
  HMAC-SHA256. I implemented generation/validation with the JDK's `Mac` to understand
  it rather than hide it behind a library. Passwords are BCrypt-hashed; the API is
  stateless (no sessions), which is why CSRF is disabled.
- **Private real-time delivery:** STOMP user destinations (`/user/queue/...`) plus a
  JWT-validated Principal on CONNECT mean each user only receives their own messages.
- **Persist-then-push:** messages/notifications are saved before the WebSocket push,
  so offline users lose nothing; REST history/conversations read from the same tables.
- **DTO records everywhere:** entities never serialize directly, so password hashes
  can't leak and there are no JSON reference loops.
- **Trade-offs / next steps:** simple in-memory broker is fine for one instance; to
  scale horizontally I'd add a broker relay (e.g. RabbitMQ) and sticky sessions or a
  shared session registry. Other next steps: typing indicators, read receipts over
  WebSocket, image uploads, pagination for long histories.
