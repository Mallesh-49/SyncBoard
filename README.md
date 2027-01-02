# CollabSpace (SyncBoard)

A real-time collaborative visual workspace for distributed engineering teams.

---

## Technology Stack

| Layer | Technology |
| :--- | :--- |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, Konva (`react-konva`) |
| **Backend** | Java 21, Spring Boot 3.5.0, Maven, Spring Web, Spring Data JPA, Spring Security, Bean Validation |
| **Authentication** | Stateless JWT (`jjwt` 0.12.6) + BCrypt password hashing |
| **Database** | PostgreSQL 16+, Flyway migrations |
| **Testing** | JUnit 5, Mockito, MockMvc, Testcontainers (backend) · Vitest, React Testing Library (frontend) |

---

## Project Structure

```text
collabspace/
├── backend/                                        # Spring Boot 3.5.0 (Java 21, Maven) API server
│   ├── pom.xml                                     # Maven build & dependencies
│   └── src/
│       ├── main/
│       │   ├── java/com/collabspace/
│       │   │   ├── CollabSpaceApplication.java     # Spring Boot entry point
│       │   │   ├── auth/                           # Registration, login, JWT filter & token provider
│       │   │   ├── board/                          # Board CRUD, RBAC permissions, member & invite management
│       │   │   ├── common/                         # Security/CORS config, ApiError DTO, GlobalExceptionHandler
│       │   │   ├── health/                         # Health-check endpoint (/api/v1/health)
│       │   │   ├── user/                           # User entity, repository, summary DTO
│       │   │   └── workspace/                      # Workspace CRUD & workspace membership
│       │   └── resources/
│       │       ├── application.yml                 # Shared base config (PostgreSQL, JPA validate, Flyway)
│       │       ├── application-dev.yml             # Dev profile (verbose SQL/app logs, localhost CORS)
│       │       ├── application-prod.yml            # Prod profile (strict env vars, minimal logs)
│       │       └── db/migration/
│       │           ├── V1__init.sql                # Baseline migration (pgcrypto extension)
│       │           └── V2__users_workspaces_boards.sql # Users, workspaces, boards, members, invites
│       └── test/                                   # Unit, MockMvc, and Testcontainers tests
├── frontend/                                       # React + TypeScript + Vite + Tailwind CSS SPA
│   ├── package.json
│   ├── vite.config.ts
│   ├── tailwind.config.js
│   └── src/
│       ├── config/env.ts                           # Typed Vite environment config
│       ├── shared/api/                             # Base fetch clients (healthApi, JWT-aware apiClient)
│       ├── features/
│       │   ├── auth/                               # AuthContext, AuthPage (Sign In / Register)
│       │   ├── workspace/                          # Workspace API & types
│       │   ├── board/                              # WorkspaceDashboard, board creation, invites & members
│       │   └── canvas/                             # Konva CanvasWorkspace (shapes, sticky notes, text, connectors, freehand)
│       ├── App.tsx                                 # Root auth-gated shell
│       └── App.test.tsx                            # Vitest + React Testing Library tests
├── .env.example                                    # Environment variable template
├── .gitignore                                      # Ignores target/, node_modules/, dist/, .env
└── README.md
```

---

## What Is Implemented

### Phase 1 — Foundation & Project Setup
- **Monorepo & Environment Config:** Root `.gitignore`, `.env.example`, and Spring profiles (`dev`, `prod`, `test`) with externalized database, CORS, and JWT configuration.
- **PostgreSQL & Flyway:** Configured `spring.jpa.hibernate.ddl-auto=validate` and Flyway migrations (`V1__init.sql` enabling `pgcrypto`).
- **Health Check:** `GET /api/v1/health` checks live PostgreSQL connectivity (`SELECT 1`) and returns `200 UP` or `503 DOWN`.
- **Global Exception Handling:** `@RestControllerAdvice` (`GlobalExceptionHandler`) standardizes JSON `ApiError` responses for validation (`400`), forbidden (`403`), not found (`404`), conflict (`409`), and sanitized internal errors (`500`).
- **CORS:** Externalized `app.cors.allowed-origins` policy applied to `/api/**`.

### Phase 2 — Authentication, Workspaces & Board Management (RBAC)
- **Database Schema (`V2__users_workspaces_boards.sql`):**
  - `users`, `workspaces`, `workspace_members` (`OWNER`, `ADMIN`, `MEMBER`)
  - `boards`, `board_members` (`OWNER`, `EDITOR`, `COMMENTER`, `VIEWER`), `board_invites` (expiring invite tokens)
- **JWT Authentication (`/api/v1/auth`):**
  - `POST /api/v1/auth/register` — Registers a user with BCrypt password hashing and returns a Bearer JWT.
  - `POST /api/v1/auth/login` — Authenticates credentials and returns a Bearer JWT.
  - `GET /api/v1/auth/me` — Returns the authenticated user's profile.
- **Workspaces (`/api/v1/workspaces`):**
  - Create workspaces (`POST /api/v1/workspaces`), list user workspaces (`GET /api/v1/workspaces`), get workspace details, list/add workspace members.
- **Boards, Roles & Invites (`/api/v1`):**
  - `POST /api/v1/workspaces/{workspaceId}/boards` & `GET /api/v1/workspaces/{workspaceId}/boards`
  - `GET/PATCH/DELETE /api/v1/boards/{boardId}` enforced via `BoardPermissionService`
  - `GET/PATCH/DELETE /api/v1/boards/{boardId}/members` for member listing, role updates, and removal
  - `POST /api/v1/boards/{boardId}/invites` & `POST /api/v1/invites/{token}/accept` for token-based board invitations
- **Frontend UI:**
  - `AuthPage` (Sign In / Register toggle) + `AuthContext` with `localStorage` JWT session restoration
  - `WorkspaceDashboard` with workspace creation/switching, board creation/selection, board member/role viewer, invite token generation, and invite acceptance

### Phase 3 — Interactive Canvas
- **Database Schema (`V3__board_elements.sql`):**
  - `board_elements` storing spatial geometry (`x`, `y`, `width`, `height`, `rotation`, `z_index`), `type` (`RECTANGLE`, `CIRCLE`, `STICKY_NOTE`, `TEXT`, `CONNECTOR`, `FREEHAND`), `style_json` (`JSONB`), `data_json` (`JSONB`), and monotonic `version`.
- **Canvas REST API (`/api/v1/boards/{boardId}/elements`):**
  - `GET /elements` (any board member), `POST /elements`, `PUT /elements/{elementId}`, `DELETE /elements/{elementId}` (requires `EDITOR` or `OWNER` via `BoardPermissionService`).
- **Interactive Konva Canvas (`CanvasWorkspace.tsx`):**
  - Tools for `Select`, `Rectangle`, `Circle`, `Sticky Note`, `Text`, `Connector` (arrow), and `Freehand` drawing.
  - Pan & wheel zoom, `Transformer` resize/rotate handles, drag-and-drop repositioning, double-click inline text editing, keyboard `Delete`/`Backspace` removal, and read-only enforcement for `VIEWER`/`COMMENTER` roles.

### Phase 4 — Real-Time Communication
- **Raw WebSocket Gateway (`/ws/boards/{boardId}`):**
  - `WebSocketAuthInterceptor` authenticates JWT tokens on handshake and enforces board membership via `BoardPermissionService`.
  - `RoomSessionManager` tracks active sessions per board room and broadcasts presence (`PRESENCE_STATE`, `USER_JOINED`, `USER_LEFT`), ephemeral cursor updates (`CURSOR_MOVE`), and role-checked element mutations (`ELEMENT_CREATE`, `ELEMENT_UPDATE`, `ELEMENT_DELETE`).
- **Frontend Real-Time Sync (`useBoardRealtime.ts`):**
  - Automatic WebSocket connection & reconnect backoff, throttled cursor broadcasting, live remote cursor overlay layer in `CanvasWorkspace`, connection status badge, and active collaborator count.

### Phase 5 — Concurrent Editing (Yjs CRDT)
- **Selective CRDT Boundary (`yjsCanvasDoc.ts`):**
  - Uses `Y.Doc` + `Y.Map<CanvasElement>` (`yjs`) for conflict-free concurrent canvas element synchronization while keeping auth, RBAC, and REST persistence server-authoritative.
- **Binary Yjs WebSocket Relay (`BoardWebSocketHandler.java`):**
  - Handles both JSON application frames (presence/cursors) and binary Yjs CRDT frames (`BinaryMessage`), enforcing `BoardRole.canEdit()` before relaying updates across the room and syncing full state to newly joined peers.

### Phase 6 — Persistence & Recovery
- **Database CRDT Storage (`V4__board_crdt_state.sql`):**
  - `board_crdt_states` stores compacted Yjs binary state (`BYTEA`) per board via `GET/PUT /api/v1/boards/{boardId}/crdt-state`.
- **Auto-Save & Offline Recovery (`offlineCrdtStorage.ts`, `useBoardRealtime.ts`):**
  - Immediately caches local CRDT updates to `localStorage` with a dirty flag, debounces server persistence (1.5s) to PostgreSQL, and automatically merges & flushes offline edits upon WebSocket reconnect or `online` browser events.

### Phase 7 — Advanced Collaboration
- **Database Schema (`V5__collaboration.sql`):**
  - `comments`, `comment_reactions`, `activity_logs`, and `notifications`.
- **Collaboration API (`/api/v1`):**
  - `GET/POST /boards/{boardId}/comments`, `PATCH /comments/{commentId}/resolve`, `POST /comments/{commentId}/reactions` (enforces `COMMENTER`+ via `BoardPermissionService.requireCommenter`).
  - Parses `@mentions` in comments to create `MENTION` notifications and records `activity_logs`.
  - `GET /boards/{boardId}/activity`, `GET /notifications`, `PATCH /notifications/{id}/read`.
- **Frontend Drawer (`CollaborationDrawer.tsx`):**
  - Slide-over panel in `CanvasWorkspace` with Comments (threads, resolve, emoji reactions, `@mentions`), Activity feed, and Notifications tabs.

### Phase 8 — Version Control for Boards
- **Database Schema (`V6__board_snapshots.sql`):**
  - `board_snapshots` storing board version number, label, serialized `elements_json` (`JSONB`), and optional `yjs_state` (`BYTEA`).
- **Versioning API (`/api/v1/boards/{boardId}/snapshots`):**
  - `GET /snapshots`, `POST /snapshots` (creates a versioned snapshot & logs `SNAPSHOT_CREATED`), and `POST /snapshots/{snapshotId}/restore` (restores board elements & logs `SNAPSHOT_RESTORED`).
- **Frontend Undo/Redo & History (`Y.UndoManager`, `HistoryDrawer.tsx`):**
  - Local `Undo` (`Ctrl+Z`) / `Redo` (`Ctrl+Y` / `Ctrl+Shift+Z`) powered by `Y.UndoManager`, plus a Version History drawer to save and restore board snapshots across connected peers.

---

## Prerequisites

- **Java 21**
- **Maven 3.9+**
- **Node.js 20+** and **npm**
- **PostgreSQL 16+** (or Docker for Testcontainers)

---

## Running Locally

### 1. Configure Environment
```bash
cp .env.example .env
```
Create the PostgreSQL database:
```sql
CREATE DATABASE collabspace;
```

### 2. Start Backend (`dev` profile)
```bash
cd backend
mvn spring-boot:run
```
Verify health:
```bash
curl http://localhost:8080/api/v1/health
```

### 3. Start Frontend
```bash
cd frontend
npm install
npm run dev
```
Open `http://localhost:5173`.

---

## Running Tests

### Backend
```bash
cd backend
mvn test
```
Includes unit and MockMvc tests (`JwtTokenProviderTest`, `AuthControllerTest`, `BoardPermissionServiceTest`, `BoardControllerTest`, `HealthControllerTest`, `GlobalExceptionHandlerTest`) plus a Testcontainers PostgreSQL context test (`CollabSpaceApplicationTests`, automatically skipped when Docker is unavailable).

### Frontend
```bash
cd frontend
npm test
npm run build
```
