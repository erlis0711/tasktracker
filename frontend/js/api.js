const API_BASE = 'http://localhost:8080';
const SESSION_KEY = 'tasktracker.session';

export class ApiError extends Error {
    constructor(message, status, data) {
        super(message);
        this.status = status;
        this.data = data;
    }
}

// ---- session (who is logged in) ----
export function getSession() {
    const raw = sessionStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;          // { token, username, roles }
}

export function hasRole(role) {
    const session = getSession();
    return session !== null && session.roles.includes(role);
}

export function logout() {
    sessionStorage.removeItem(SESSION_KEY);
    window.location.href = 'index.html';
}

// ---- login: POST /api/login -----
export async function login(username, password) {
    let response;
    try {
        response = await fetch(`${API_BASE}/api/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ username, password }),
        });
    } catch (networkError) {
        throw new ApiError('Cannot reach the API (server down or CORS blocked). Check the console.', 0);
    }
    if (response.status === 401) {
        throw new ApiError('Wrong username or password', 401);
    }
    if (!response.ok) {
        throw new ApiError(`Login failed (${response.status})`, response.status);
    }
    const data = await response.json();
    const session = { token: data.access_token, username: data.username, roles: data.roles };
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
    return session;
}

// ---- every other call -----

export async function api(path, { method = 'GET', body } = {}) {
    const headers = {};
    const session = getSession();
    if (session) {
        headers['Authorization'] = `Bearer ${session.token}`;
    }
    if (body !== undefined) {
        headers['Content-Type'] = 'application/json';
    }

    let response;
    try {
        response = await fetch(`${API_BASE}${path}`, {
            method,
            headers,
            body: body !== undefined ? JSON.stringify(body) : undefined,
        });
    } catch (networkError) {
        throw new ApiError('Cannot reach the API (server down or CORS blocked). Check the console.', 0);
    }

    if (response.status === 401) {
        sessionStorage.removeItem(SESSION_KEY);
        window.location.href = 'index.html?expired=1';
        throw new ApiError('Your session expired, please log in again', 401);
    }

    if (response.status === 204) {
        return null;
    }

    const data = await response.json().catch(() => null);

    if (!response.ok) {
        throw new ApiError(errorMessage(response.status, data), response.status, data);
    }
    return data;
}

function errorMessage(status, data) {
    if (status === 403) {
        return data && data.error && data.error !== 'Forbidden'
            ? `Not allowed: ${data.error}`
            : 'Not allowed: your role cannot do this.';
    }
    if (status === 422 && data && data.fields) {
        return 'Please check: ' + data.fields.map(f => `${f.field} (${f.code})`).join(', ');
    }
    return (data && (data.error || data.message)) || `Request failed (${status})`;
}