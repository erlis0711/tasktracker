# Task Tracker frontend

Plain HTML, CSS, and JavaScript (ES modules) UI for the Task Tracker Grails API. It lives in this repo under `frontend/` so everything can be committed together, but it is **not** part of the Grails/Gradle build (Gradle only compiles `grails-app/` and `src/`).

There is no bundler, npm install, or compile step.

## How to run

The API must already be running on [http://localhost:8080](http://localhost:8080) (`./gradlew bootRun` from the project root; see the [root README](../README.md)).

From this directory:

```bash
cd frontend
python3 -m http.server 5173
```

Open [http://localhost:5173](http://localhost:5173). Use **`localhost`, not `127.0.0.1`**: the API's CORS config allows exactly the origin `http://localhost:5173`.

The server has to be started **inside** `frontend/`. Started from the project root, `http://localhost:5173/` shows a directory listing (`grails-app`, `frontend`, `build.gradle`, …) instead of the login page.

### Demo accounts

| Username | Password | Roles |
| --- | --- | --- |
| `admin` | `admin123` | Admin (and `ROLE_USER`) |
| `alice` | `alice123` | Manager |
| `bob` | `bob123` | Member |

These are seeded by the backend on first start. Details and the full API are in the [root README](../README.md).

## Pages

| File | Route | Purpose |
| --- | --- | --- |
| `index.html` | `/` or `/index.html` | Login. If a session already exists, redirects to the dashboard. If the URL has `?expired=1`, shows a session-expired message. |
| `dashboard.html` | `/dashboard.html` | "My tasks" (assigned to the current user, with a status dropdown) and the projects the user can see. |
| `project.html` | `/project.html?id={id}` | One project: members and tasks. The id is the query string that `project.js` reads. |
| `users.html` | `/users.html` | User list and make / remove manager. Meant for admins only. |

What each role sees (the backend still enforces permissions even if someone opens a URL by hand):

| UI | Admin | Manager | Member |
| --- | --- | --- | --- |
| Users link in the header | Yes | Hidden | Hidden |
| Create-project form (dashboard) | Yes | Hidden | Hidden |
| Projects list | All projects | Projects they belong to | Projects they belong to |
| Delete project, add/remove members | Yes | Hidden | Hidden |
| Create-task form; assign and delete task controls | Yes | Yes (in projects they belong to) | Hidden |
| Status dropdown on a project task | Every task | Only tasks assigned to them | Only tasks assigned to them |
| Users page (`GET /api/users`) | Full list and role buttons | Page may load, API returns 403 | Same as manager |

The admin card on the users page has no "make manager" button. After a role change, the UI tells you that the user must log in again.

## JavaScript modules

| File | Role |
| --- | --- |
| `js/api.js` | The only file that talks to the API. Defines `API_BASE` (`http://localhost:8080`), session helpers, `login()`, and `api()`. Attaches the Bearer token, parses JSON, and turns HTTP errors into `ApiError`. |
| `js/ui.js` | Shared helpers: `el()` (safe DOM creation with `textContent`), `requireLogin()`, `showMessage()`, `applyRoleVisibility()`, `renderHeader()`, status badges. |
| `js/login.js` | Login form on `index.html`: `POST /api/login`, then redirect to the dashboard. |
| `js/dashboard.js` | Loads `GET /api/tasks` and `GET /api/projects`; handles create-project for admins. |
| `js/project.js` | Loads one project and its tasks; members, assign, status, create, and delete, according to role. |
| `js/users.js` | Loads `GET /api/users` and `PUT` / `DELETE /api/users/{id}/manager`. |

`css/style.css` is linked from every HTML file as `href="css/style.css"` (a path relative to the page).

## Authentication and session storage

- On login, `login()` saves `{ token, username, roles }` in **`sessionStorage`** under the key `tasktracker.session`.
- That storage is **per tab**. It is not shared with other tabs, and it is cleared when the tab is closed. The app does not use `localStorage`.
- `api()` sends `Authorization: Bearer <token>` on every request after login.
- **Log out** calls `sessionStorage.removeItem(...)` and redirects to `index.html`. The server is not notified; a token copied earlier remains valid until it expires (plugin default: 1 hour).
- A **401** on a later request (expired or invalid token) clears the session and redirects to `index.html?expired=1`.

Changing a user's roles in the database does not update an existing token. The user has to log in again to receive a JWT that contains the new roles.

## Role visibility

Two mechanisms hide UI the current user should not use. Neither is real security.

1. **Static HTML.** Elements already in the `.html` files can carry `data-role="ROLE_ADMIN"` or `data-role="ROLE_ADMIN ROLE_MANAGER"`. `renderHeader()` calls `applyRoleVisibility()`, which hides a node unless the session has at least one of the listed roles (`.some`).
2. **Elements created in JavaScript** (task cards, member "Remove" buttons, assignee dropdowns) are not in the HTML when `applyRoleVisibility()` runs. Those are created only inside `if` checks in `project.js` (`isAdmin`, `canManageTasks`, or "this task is assigned to me").

The real checks are on the server: `@Secured` and the service layer. A member can still type `users.html` or `project.html?id=…` in the address bar; the API will answer 403 when they are not allowed, and the page shows that error.

## Troubleshooting

**CSS (or JS) does not load; the page looks unstyled.** The usual cause is starting `python3 -m http.server 5173` in the project root instead of in `frontend/`. Stop the server (Ctrl+C), `cd frontend`, and start it again. Also confirm each page has `<link rel="stylesheet" href="css/style.css">` and that the file is `frontend/css/style.css` (Linux file names are case-sensitive).

**Directory listing for `/`.** Same cause: the server is not running in `frontend/`, so there is no `index.html` at the site root.

**CORS errors in the browser console, or "Cannot reach the API".** Open the UI at `http://localhost:5173`, not `http://127.0.0.1:5173`. Confirm the API is up on port 8080. CORS only allows origin `http://localhost:5173`.

**Network tab shows 304 for HTML or CSS.** The browser is using a cached copy. Hard-reload with Ctrl+Shift+R, or enable "Disable cache" in DevTools while it is open.

**"Your session expired or your roles changed."** The JWT is past its expiry (default 1 hour) or the token was rejected. Log in again.

**Logged in as bob, opened a project by URL, red error.** If bob is not a member of that project, `GET /api/projects/{id}` returns 403. That is expected. Project ids come from your database; check the `id=` in the address bar after opening the project as admin.

**I started the frontend, then changed code, but nothing changed.** Hard-reload (see 304 above). `sessionStorage` is per tab, so a new tab does not inherit the login.


