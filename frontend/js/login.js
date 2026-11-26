import { login, getSession } from './api.js';
import { showMessage } from './ui.js';

// If already logged in, go straight to the dashboard.
if (getSession()) {
    window.location.href = 'dashboard.html';
}

if (new URLSearchParams(window.location.search).has('expired')) {
    showMessage('Your session expired or your roles changed. Please log in again.', 'info');
}

const form = document.getElementById('login-form');

form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const username = document.getElementById('username').value.trim();
    const password = document.getElementById('password').value;
    try {
        await login(username, password);
        window.location.href = 'dashboard.html';
    } catch (error) {
        showMessage(error.message);
    }
});