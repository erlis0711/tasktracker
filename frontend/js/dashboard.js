import { api } from './api.js';
import { el, renderHeader, showMessage, statusBadge, STATUSES } from './ui.js';

renderHeader();           // hides admin-only parts for non-admins

// ---------- My tasks ----------
async function loadMyTasks() {
    const tasks = await api('/api/tasks');
    const box = document.getElementById('my-tasks');
    box.replaceChildren();
    if (tasks.length === 0) {
        box.append(el('p', { className: 'muted', text: 'No tasks assigned to you.' }));
    }
    for (const task of tasks) {
        box.append(taskCard(task));
    }
}

function taskCard(task) {
    return el('article', { className: 'card task' }, [
        el('div', { className: 'card-head' }, [
            el('h3', { text: task.title }),
            statusBadge(task.status),
        ]),
        el('p', { className: 'muted small', text: `${task.project.name} · priority ${task.priority}` +
                (task.dueDate ? ` · due ${task.dueDate}` : '') }),
    ]);
}

function statusSelect(task) {
    const select = el('select');
    for (const status of STATUSES) {
        const option = el('option', { text: status.replace('_', ' '), attrs: { value: status } });
        if (status === task.status) option.selected = true;
        select.append(option);
    }
    select.addEventListener('change', async () => {
        try {
            await api(`/api/tasks/${task.id}/status`, { method: 'PATCH', body: { status: select.value } });
            showMessage(`"${task.title}" is now ${select.value.replace('_', ' ')}`, 'success');
            await loadMyTasks();
        } catch (error) {
            showMessage(error.message);
            select.value = task.status;
        }
    });
    return select;
}

// ---------- Projects ----------
async function loadProjects() {
    const projects = await api('/api/projects');
    const box = document.getElementById('projects');
    box.replaceChildren();
    if (projects.length === 0) {
        box.append(el('p', { className: 'muted', text: 'You are not in any project yet.' }));
    }
    for (const project of projects) {
        const card = el('a', { className: 'card project', attrs: { href: `project.html?id=${project.id}` } }, [
            el('h3', { text: project.name }),
            el('p', { className: 'muted', text: project.description || 'No description' }),
            el('p', { className: 'small', text: `${project.members.length} members · ${project.taskCount} tasks` }),
        ]);
        box.append(card);
    }
}

// ---------- Create project (admin) ----------
const form = document.getElementById('create-project-form');

form.addEventListener('submit', async (event) => {
    event.preventDefault();
    const project_name = document.getElementById('project-name').value.trim();
    const project_description = document.getElementById('project-description').value;
    try {
        await api(`/api/projects`, { method: 'POST', body: { name: project_name, description: project_description } });
        showMessage(`"${project_name}" created successfully.`, 'success');
        form.reset();
        await loadProjects();
    } catch (error) {
        showMessage(error.message);
    }
});

// ---------- Start ----------
Promise.all([loadMyTasks(), loadProjects()])
    .catch(error => showMessage(error.message));