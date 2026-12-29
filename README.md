# O-Notes

A clean, responsive private notes web app that works on phones and laptops, backed by Java Spring Boot, Spring Security, and PostgreSQL.

## Features

- Sign up, log in, and log out with a username and password
- Passwords hashed with **BCrypt** (never stored in plain text)
- Add, edit, delete, and search notes (live search across titles and content)
- Mark notes as done / active and filter by **All**, **Active**, or **Done**
- Strict per-user data isolation enforced on the server
- Responsive light & dark UI with keyboard shortcuts (`/` to search, `N` for new note, `Ctrl+Enter` to save)
- Ready for free cloud deployment with PostgreSQL (`Dockerfile`, `render.yaml`, automatic `DATABASE_URL` parsing)

## Tech Stack

- **Frontend:** HTML, CSS, JavaScript (served by Spring Boot)
- **Backend:** Java 21, Spring Boot 4.0, Spring Security, Spring Data JPA, Bean Validation
- **Database:** PostgreSQL
- **Security:** BCrypt password hashing, `HttpOnly` + `SameSite=Lax` sessions, CSRF protection (`XSRF-TOKEN` cookie + `X-XSRF-TOKEN` header), strict owner checks on every query

## Run Locally

1. Start PostgreSQL (easiest with Docker):
   ```bash
   docker compose up -d
   ```
2. Run the app:
   - Windows (PowerShell): `.\mvnw.cmd spring-boot:run`
   - macOS / Linux: `./mvnw spring-boot:run`
3. Open <http://localhost:8080> in your browser.

To run the automated test suite (uses an in-memory database, no Docker required):
```bash
.\mvnw.cmd test
```

## Deploy Free (Get a Public Link)

### Recommended free forever stack: **Neon (PostgreSQL)** + **Render (Spring Boot)**

1. **Create a free PostgreSQL database on [Neon](https://neon.tech):**
   - Sign in → **New Project** → copy the PostgreSQL connection string (`postgresql://...sslmode=require`).
   - *(Neon's free tier stays alive permanently, unlike Render's free Postgres which expires after 30 days.)*
2. **Push this project to a GitHub repository.**
3. **Deploy on [Render](https://render.com):**
   - Click **New +** → **Blueprint** (or **Web Service** → choose your GitHub repo).
   - Render detects the `Dockerfile` and `render.yaml` automatically.
   - When prompted for `DATABASE_URL`, paste your Neon connection string.
   - Wait ~3 minutes for the Docker build to finish.
   - Open your public `https://<your-app>.onrender.com` link from any phone or laptop!

> **Note:** On Render's free tier, the app sleeps after 15 minutes of inactivity and wakes up automatically in ~30–60 seconds when you open the link. Your notes stay saved permanently in PostgreSQL.
