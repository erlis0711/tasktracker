import { getSession, hasRole, logout } from './api.js';

export function el(tag, { className, text, attrs } = {}, children = []) {
    const node = document.createElement(tag);
    if (className) node.className = className;
    if (text !== undefined && text !== null) node.textContent = text;
    if (attrs) {
        for (const [name, value] of Object.entries(attrs)) node.setAttribute(name, value);
    }
    for (const child of children) node.append(child);
    return node;
}

// Send people without a token to the login page. Returns the session.
export function requireLogin() {
    const session = getSession();
    if (!session) {
        window.location.href = 'index.html';
        throw new Error('Not logged in');
    }
    return session;
}

export function showMessage(text, type = 'error') {
    const box = document.getElementById('message');
    box.textContent = text;
    box.className = `message ${type}`;
    box.hidden = false;
    if (type === 'success') {
        setTimeout(() => { box.hidden = true; }, 3000);
    }
}

export function applyRoleVisibility() {
    document.querySelectorAll('[data-role]').forEach(node => {
        const allowed = node.dataset.role.split(' ');
        node.hidden = !allowed.some(role => hasRole(role));
    });
}

export function renderHeader() {
    const session = requireLogin();
    document.getElementById('who').textContent =
        `${session.username} · ${session.roles.map(r => r.replace('ROLE_', '')).join(', ')}`;
    document.getElementById('logout').addEventListener('click', logout);
    applyRoleVisibility();
    return session;
}

export const STATUSES = ['TODO', 'IN_PROGRESS', 'DONE'];

export function statusBadge(status) {
    return el('span', { className: `badge status-${status.toLowerCase()}`, text: status.replace('_', ' ') });
}