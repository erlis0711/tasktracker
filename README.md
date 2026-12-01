# Task Tracker

A small Grails REST API and vanilla JavaScript frontend for tracking projects and tasks. This is a local demo (roles, JWT authentication, PostgreSQL) intended for a team walkthrough, not a production deployment.

The frontend lives in [`frontend/`](frontend/) so the whole demo is one Git repository. It is not part of the Grails/Gradle build.

## Features

- JWT-secured REST API (`POST /api/login`, `Authorization: Bearer` on later requests)
- Three roles: admin (`ROLE_ADMIN`), manager (`ROLE_MANAGER`), and member (`ROLE_USER`)
- Projects with members and tasks (status, priority, assignee, due date)
- Browser UI with no build step (plain HTML, CSS, and ES modules)
- Spock unit tests for task status rules

## Tech stack

| Piece | Version / notes |
| --- | --- |
| Grails | 8.0.0 (`gradle.properties`) |
| Java | 21 (`compileJava.options.release` in `build.gradle`) |
| Gradle | 9.8.0 (wrapper) |
| Persistence | GORM with Hibernate 5, PostgreSQL (HikariCP) |
| Security | Grails Spring Security and Spring Security REST (JWT) |
| Tests | Spock (`TaskServiceSpec`); Mockito and Testcontainers are on the test classpath |
| Frontend | HTML, CSS, vanilla JavaScript (ES modules), served with Python's `http.server` |

The API listens on port **8080** (Spring Boot default; the frontend hard-codes `http://localhost:8080`). The UI is served on port **5173**.

## Project structure

```
tasktracker/
├── build.gradle
├── gradle.properties
├── gradlew
├── grails-app/
│   ├── conf/            application.yml (CORS, security, datasource)
│   ├── controllers/     UrlMappings and API controllers
│   ├── domain/          User, Role, UserRole, Project, Task
│   ├── init/            Application and BootStrap (demo data)
│   └── services/        Project, task, and user rules
├── src/
│   ├── main/groovy/     enums, exceptions, JSON mapping
│   └── test/            Spock tests and test datasource config
└── frontend/            vanilla JS UI (see frontend/README.md)
    ├── css/
    ├── js/
    ├── index.html
    ├── dashboard.html
    ├── project.html
    └── users.html
```

## Prerequisites

- **Java 21**
- **PostgreSQL** running locally
- **Python 3**, only to serve the static frontend
- The Gradle wrapper (`./gradlew`) is included; you do not need a separate Gradle install

IntelliJ on Fedora is fine: run the API from the IDE or from a terminal in the project root (`~/IdeaProjects/tasktracker`).

## PostgreSQL setup

Credentials and database names come from `grails-app/conf/application.yml`:

| Environment | Database | User | Password | `dbCreate` |
| --- | --- | --- | --- | --- |
| development (`./gradlew bootRun`) | `tasktracker` | `tracker_user` | `tracker_pass` | `update` |
| test profile in `application.yml` | `tasktracker_test` | `tracker_user` | `tracker_pass` | `update` |
| production profile | `tasktracker` | `tracker_user` | `tracker_pass` | `none` |

Create the role and the development database (and the test database if you want the YAML test profile to work against localhost):

```sql
CREATE USER tracker_user WITH PASSWORD 'tracker_pass';
CREATE DATABASE tasktracker OWNER tracker_user;
CREATE DATABASE tasktracker_test OWNER tracker_user;
```

GORM `dbCreate: update` creates and updates tables on startup in development. Demo users and sample projects are inserted by `BootStrap.groovy` only when the `user` table is empty.

**Tests:** the one unit test in this repo, `TaskServiceSpec`, uses in-memory GORM (`DataTest`) and does not need PostgreSQL. `src/test/resources/application-test.yml` points any test that uses the Spring/Grails test datasource at Testcontainers (`jdbc:tc:postgresql:12:///postgres`), which overrides the localhost `tasktracker_test` URL in `application.yml`.

## How to run

Use two terminals. Start the API first.

**Backend** (project root):

```bash
./gradlew bootRun
```

The API is at [http://localhost:8080](http://localhost:8080).

**Frontend:**

```bash
cd frontend
python3 -m http.server 5173
```

Open [http://localhost:5173](http://localhost:5173). Use `localhost`, not `127.0.0.1`: CORS in `application.yml` allows only the origin `http://localhost:5173` (and only the `Content-Type` and `Authorization` request headers) for `/api/**`.

The HTTP server must be started **inside** `frontend/`. If you start it in the project root, the browser will show a directory listing instead of the login page, and the CSS/JS paths will be wrong. See [frontend/README.md](frontend/README.md) for UI details and troubleshooting.

## Demo accounts

Created by `grails-app/init/com/erlis/tasktracker/BootStrap.groovy` on first start (local demo only):

| Username | Password | Roles | Seed data |
| --- | --- | --- | --- |
| `admin` | `admin123` | `ROLE_ADMIN`, `ROLE_USER` | Not a member of the sample projects; admins can still see and manage everything |
| `alice` | `alice123` | `ROLE_USER`, `ROLE_MANAGER` | Member of **Website** and **Mobile app** |
| `bob` | `bob123` | `ROLE_USER` | Member of **Website** only |

Sample tasks: *Design homepage* (Website, assigned to alice, `HIGH`, due in 7 days), *Write About page* (Website, assigned to bob), *Set up project* (Mobile app, assigned to alice, `IN_PROGRESS`).

There is no API for creating users; these three accounts are the ones the demo ships with.

## Roles and permissions

Every user has `ROLE_USER`. Admin and manager are extra authorities on top of that. Hiding a button in the frontend is only for a tidier UI: the server enforces these rules on every request (`@Secured` and service checks).

| Capability | Admin | Manager | Member |
| --- | --- | --- | --- |
| List and view projects | All projects | Only projects they belong to | Only projects they belong to |
| Create or delete a project | Yes | No | No |
| Add or remove project members | Yes | No | No |
| List users; grant or revoke `ROLE_MANAGER` | Yes | No | No |
| Create, assign, or delete tasks | Any project | Only in projects they belong to | No |
| Change task status | Any task | Only tasks assigned to them | Only tasks assigned to them |
| `GET /api/tasks` (my tasks) | Tasks assigned to them | Tasks assigned to them | Tasks assigned to them |

A manager who is not a member of a project cannot manage its tasks: `TaskService` reuses the same membership check as `GET /api/projects/{id}`. Status changes are **not** a manager privilege; only the assignee or an admin may change status (`"Only the assignee can change the status of this task"`).

## Authentication

1. `POST /api/login` with `{"username":"...","password":"..."}` is handled by a **Spring Security REST filter**, not by a controller or `UrlMappings.groovy`.
2. On success the plugin returns JSON that includes `username`, `roles`, and `access_token`. The frontend stores `{ token, username, roles }` in `sessionStorage` under `tasktracker.session`.
3. Every later API call must send `Authorization: Bearer <access_token>`.
4. Token lifetime is **not** set in this project's YAML, so the Spring Security REST default applies: **3600 seconds** (1 hour). After that, requests return 401; the frontend clears the session and redirects to the login page with `?expired=1`.
5. **Log out** only removes the token from `sessionStorage`. The server does not keep a session or a denylist, so a copied token still works until it expires.
6. Role changes (make / remove manager) update the database only. The roles inside an existing JWT stay as they were until the user logs in again and receives a new token.

Passwords are hashed on save (`UserPasswordEncoderListener`). The JWT signing secret in `application.yml` is a placeholder and **must be changed** before any non-local use.

## API endpoints

Unless noted, all routes below require a valid Bearer token. `POST /api/login` is the exception.

Successful creates return **201**. Successful deletes of a project or a task return **204** with an empty body.

| Method | Path | Who may call it | Notes |
| --- | --- | --- | --- |
| `POST` | `/api/login` | Anyone | Body: `{"username","password"}`. Not listed in `UrlMappings`. |
| `GET` | `/api/me` | Authenticated | Current user: `id`, `username`, `roles`. |
| `GET` | `/api/users` | `ROLE_ADMIN` | All users with roles, sorted by username. |
| `PUT` | `/api/users/{id}/manager` | `ROLE_ADMIN` | Grants `ROLE_MANAGER`. |
| `DELETE` | `/api/users/{id}/manager` | `ROLE_ADMIN` | Revokes `ROLE_MANAGER`. |
| `GET` | `/api/projects` | Authenticated | Admin: all projects. Others: projects they belong to. |
| `POST` | `/api/projects` | `ROLE_ADMIN` | Body: `{"name","description"}`. |
| `GET` | `/api/projects/{id}` | Authenticated member or admin | Others get 403: `"You are not a member of this project"`. |
| `DELETE` | `/api/projects/{id}` | `ROLE_ADMIN` | Also deletes the project's tasks. |
| `POST` | `/api/projects/{id}/members` | `ROLE_ADMIN` | Body: `{"userId"}`. |
| `DELETE` | `/api/projects/{id}/members/{userId}` | `ROLE_ADMIN` | Unassigns that user's tasks in the project. |
| `GET` | `/api/projects/{projectId}/tasks` | Authenticated member or admin | |
| `POST` | `/api/projects/{projectId}/tasks` | `ROLE_ADMIN` or `ROLE_MANAGER` (and member, unless admin) | Body: `{"title","description","priority","dueDate","assigneeId"}`. `title` is required. `priority` is `LOW`, `MEDIUM` (default), or `HIGH`. `dueDate` is `YYYY-MM-DD`. `assigneeId` must be a project member. |
| `GET` | `/api/tasks` | Authenticated | Tasks assigned to the current user. |
| `GET` | `/api/tasks/{id}` | Authenticated member of the task's project, or admin | |
| `PUT` | `/api/tasks/{id}/assignee` | `ROLE_ADMIN` or `ROLE_MANAGER` (and member, unless admin) | Body: `{"userId"}`. `userId` may be `null` to unassign. The assignee must be a project member. |
| `PATCH` | `/api/tasks/{id}/status` | Authenticated assignee or admin | Body: `{"status"}`. Values: `TODO`, `IN_PROGRESS`, `DONE` (default on create: `TODO`). |
| `DELETE` | `/api/tasks/{id}` | `ROLE_ADMIN` or `ROLE_MANAGER` (and member, unless admin) | |

## Error responses

| Status | When | Body |
| --- | --- | --- |
| **401** | Bad login, or missing / invalid / expired token | Login failure has no useful body (the frontend shows a fixed message). Other endpoints: Spring Security rejects the request before the controller. |
| **403** from `@Secured` | Authenticated, but the action's required role is missing | Spring Security's default JSON, including `"error": "Forbidden"`. |
| **403** from a service | A domain rule failed (not a member, or not the assignee) | `{"error": "<message>"}` — for example `"You are not a member of this project"` or `"Only the assignee can change the status of this task"`. |
| **404** | Project, task, or user does not exist | `{"error": "<message>"}` — for example `"Project 10 not found"`. |
| **400** | Bad argument or unparseable date | `{"error": "<message>"}`. Unknown enum values (status or priority) surface as `IllegalArgumentException`. Dates must look like `2026-12-01`. |
| **422** | Domain validation failed (blank title, duplicate project name, and similar) | `{"error":"Validation failed","fields":[{"field":"...","code":"..."}]}`. |

## Example curl

```bash
# Log in and print the JSON (includes access_token, username, and roles)
curl -s -X POST http://localhost:8080/api/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","password":"alice123"}'

# Then call an authenticated endpoint (paste the token)
curl -s -w ' [%{http_code}]\n' http://localhost:8080/api/tasks \
  -H "Authorization: Bearer <access_token>"
```

## Running tests

From the project root:

```bash
./gradlew test
```

This runs `src/test/groovy/com/erlis/tasktracker/TaskServiceSpec.groovy`, which covers who may change a task's status (assignee, other member, admin, and an unknown status). The HTML report is written under `build/reports/tests/test/`. There are no integration tests in `src/integration-test/` yet.

## Known limitations

- **No user-creation (or user-deletion) endpoint.** Demo users come from `BootStrap.groovy`.
- **Stateless JWT.** Logging out only clears the browser tab's `sessionStorage`. A token that has been copied still works until it expires.
- **Role changes need a new login.** The JWT is not updated in place.
- **JWT secret is a placeholder** (`grails.plugin.springsecurity.rest.token.storage.jwt.secret` in `application.yml`). Change it to a long random string before any non-local deployment.
- **CORS is local-only** (`http://localhost:5173`). The frontend is not packaged into the Grails WAR.
- **The production datasource** in `application.yml` still points at `localhost:5432/tasktracker` with `dbCreate: none`. It is not production-ready as checked in.



---

## Grails 8.0.0 Documentation

- [User Guide](https://grails.apache.org/docs/8.0.0/guide/index.html)
- [API Reference](https://grails.apache.org/docs/8.0.0/api/index.html)
- [Grails Guides](https://guides.grails.org/index.html)
---

## Feature mockito documentation

- [https://site.mockito.org](https://site.mockito.org)

## Feature spring-boot-devtools documentation

- [Grails SpringBoot Developer Tools documentation](https://docs.spring.io/spring-boot/reference/using/devtools.html)

## Feature views-json documentation

- [Grails JSON Views documentation](https://grails.apache.org/docs/8.0.0/guide/theWebLayer.html)

