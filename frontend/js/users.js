import { api } from './api.js';
import { el, renderHeader, showMessage } from './ui.js';

renderHeader();

async function loadUsers() {
    const users = await api('/api/users');
    const box = document.getElementById('users');
    box.replaceChildren();
    for (const user of users) {
        const isManager = user.roles.includes('ROLE_MANAGER');
        const isAdminUser = user.roles.includes('ROLE_ADMIN');
        const button = el('button', {
            className: isManager ? 'small-btn' : 'small-btn primary',
            text: isManager ? 'Remove manager role' : 'Make manager',
        });

        button.addEventListener('click', async () => {
            try {
                await api(`/api/users/${user.id}/manager`, { method: isManager ? 'DELETE' : 'PUT' });
                showMessage(`${user.username} updated. They must log in again to get the new role.`, 'success');
                await loadUsers();
            } catch (error) {
                showMessage(error.message);
            }
        });

        box.append(el('article', { className: 'card' }, [
            el('h3', { text: user.username }),
            el('p', {}, user.roles.map(role => el('span', { className: 'badge role', text: role.replace('ROLE_', '') }))),
            isAdminUser ? el('p', { className: 'muted small', text: 'Admin' }) : button,
        ]));
    }
}

loadUsers().catch(error => showMessage(error.message));