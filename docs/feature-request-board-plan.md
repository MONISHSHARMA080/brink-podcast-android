# Feature Request Board — Implementation Plan

In-app feature request & voting board for Brink, powered by **Cloudflare Workers + D1 (SQLite) + Effect 4**, with privacy-preserving **Google Sign-In** (user emails are never stored or displayed).

## Architecture Overview

- **Backend**: Cloudflare Workers (free tier: 100k req/day) + Cloudflare D1 serverless SQLite (free tier: 5M reads/day, 100k writes/day, 500 MB/DB).
- **Framework**: Effect 4 (`effect` + `@effect/sql-d1`) using `HttpApiBuilder.toWebHandler` on Workers.
- **Auth & Privacy**:
  - Android signs in with Google via **Credential Manager** and obtains a Google ID token.
  - Worker verifies the ID token signature & `aud`/`iss`/`exp` claims against Google's public JWKS.
  - Worker hashes the `sub` claim with SHA-256 (plus a server salt secret) into an opaque `user_id`.
  - **No email column in D1** and no email ever returned in API responses. Author display is either a generated anonymous handle (e.g., `Listener #4821`) or optional Google first name only.

## D1 SQLite Schema

```sql
CREATE TABLE IF NOT EXISTS users (
  id TEXT PRIMARY KEY,           -- SHA-256(salt + google_sub)
  display_name TEXT NOT NULL,    -- anonymous handle or first name only (never email)
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS feature_requests (
  id TEXT PRIMARY KEY,
  author_id TEXT NOT NULL REFERENCES users(id),
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  status TEXT NOT NULL DEFAULT 'open', -- open | planned | in_progress | shipped
  vote_count INTEGER NOT NULL DEFAULT 1,
  created_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS votes (
  request_id TEXT NOT NULL REFERENCES feature_requests(id) ON DELETE CASCADE,
  user_id TEXT NOT NULL REFERENCES users(id),
  created_at INTEGER NOT NULL,
  PRIMARY KEY (request_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_requests_votes ON feature_requests (vote_count DESC, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_requests_status ON feature_requests (status, vote_count DESC);
```

## API Endpoints

- `GET /v1/requests?sort=top|new&status=all|open|planned|in_progress|shipped` — List requests (includes `hasVoted` when Bearer token is present).
- `POST /v1/requests` — Authenticated. Create a new feature request (auto-upvotes by author).
- `POST /v1/requests/:id/vote` — Authenticated. Atomically toggle upvote (`INSERT`/`DELETE` in `votes` + update `vote_count`).
- `PATCH /v1/admin/requests/:id/status` — Admin-key protected. Update request status (`open`, `planned`, `in_progress`, `shipped`).

## Implementation Checklist

- [ ] Scaffold Cloudflare Worker + D1 + Effect 4 API (e.g. `backend/feedback-api/`)
- [ ] Configure D1 migrations and Google JWKS token verification middleware
- [ ] Add Google Sign-In via Android Credential Manager in Brink (requesting ID token only; no email stored/shown)
- [ ] Build native Jetpack Compose Feature Request Board screen (linked from Settings) with upvote toggle, status chips, and submit sheet
- [ ] Deploy Worker + D1 database and wire production base URL into Brink
