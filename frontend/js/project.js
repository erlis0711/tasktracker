// js/project.js — runs on project.html?id=7
import { api, hasRole } from './api.js';
import { el, renderHeader, showMessage, statusBadge, STATUSES } from './ui.js';

const session = renderHeader();
const projectId = new URLSearchParams(window.location.search).get('id');
const isAdmin = hasRole('ROLE_ADMIN');
const canManageTasks = isAdmin || hasRole('ROLE_MANAGER');
let project = null;                        // filled by loadProject()

// ---------- Load everything ----------
async function loadProject() {
    project = await api(`/api/projects/${projectId}`);
    document.getElementById('project-name').textContent = project.name;
    document.getElementById('project-description').textContent = project.description || '';
    renderMembers();
    fillAssigneeSelect(document.getElementById('task-assignee'), null);
    if (isAdmin) await fillAddMemberSelect();
    await loadTasks();
}

// ---------- Members ----------
function renderMembers() {
    const list = document.getElementById('members');
    list.replaceChildren();
    for (const member of project.members) {
        const item = el('li', { className: 'member' }, [el('span', { text: member.username })]);
        if (isAdmin) {
            const removeButton = el('button', { className: 'small-btn', text: 'Remove' });
            removeButton.addEventListener('click', () => removeMember(member));
            item.append(removeButton);
        }
        list.append(item);
    }
}

async function removeMember(member) {
    if (!confirm(`Remove ${member.username} from ${project.name}?`)) return;
    try {
        await api(`/api/projects/${projectId}/members/${member.id}`, { method: 'DELETE' });
        showMessage(`${member.username} removed`, 'success');
        await loadProject();
    } catch (error) {
        showMessage(error.message);
    }
}

async function fillAddMemberSelect() {
    const users = await api('/api/users');   // admin only
    const memberIds = project.members.map(m => m.id);
    const select = document.getElementById('add-member-select');
    select.replaceChildren(el('option', { text: 'Choose a user…', attrs: { value: '' } }));
    for (const user of users.filter(u => !memberIds.includes(u.id))) {
        select.append(el('option', { text: user.username, attrs: { value: user.id } }));
    }
}

document.getElementById('add-member-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const userId = Number(document.getElementById('add-member-select').value);
    try {
        await api(`/api/projects/${projectId}/members`, { method: 'POST', body: { userId } });
        showMessage('Member added', 'success');
        await loadProject();
    } catch (error) {
        showMessage(error.message);
    }
});

// ---------- Tasks ----------
async function loadTasks() {
    const tasks = await api(`/api/projects/${projectId}/tasks`);
    const box = document.getElementById('tasks');
    box.replaceChildren();
    if (tasks.length === 0) {
        box.append(el('p', { className: 'muted', text: 'No tasks yet.' }));
    }
    for (const task of tasks) {
        box.append(taskCard(task));
    }
}

function taskCard(task) {
    const card = el('article', { className: 'card task' }, [
        el('div', { className: 'card-head' }, [el('h3', { text: task.title }), statusBadge(task.status)]),
        el('p', { className: 'muted small', text: `priority ${task.priority}` +
                (task.dueDate ? ` · due ${task.dueDate}` : '') +
                ` · ${task.assignee ? 'assigned to ' + task.assignee.username : 'unassigned'}` }),
    ]);

    // Status dropdown: only for the assignee (or an admin). The server checks this too.
    const isMine = task.assignee && task.assignee.username === session.username;
    if (isMine || isAdmin) {
        card.append(el('label', { className: 'small', text: 'Status ' }, [statusSelect(task)]));
    }

    // Assign + delete: admin or manager
    if (canManageTasks) {
        const assignSelect = el('select');
        fillAssigneeSelect(assignSelect, task.assignee);
        assignSelect.addEventListener('change', async () => {
            const userId = assignSelect.value ? Number(assignSelect.value) : null;
            try {
                await api(`/api/tasks/${task.id}/assignee`, { method: 'PUT', body: { userId } });
                showMessage('Task reassigned', 'success');
                await loadTasks();
            } catch (error) {
                showMessage(error.message);
                await loadTasks();
            }
        });

        const deleteButton = el('button', { className: 'small-btn danger', text: 'Delete' });
        deleteButton.addEventListener('click', async () => {
            if (!confirm(`Delete "${task.title}"?`)) return;
            try {
                await api(`/api/tasks/${task.id}`, { method: 'DELETE' });
                showMessage('Task deleted', 'success');
                await loadTasks();
            } catch (error) {
                showMessage(error.message);
            }
        });

        card.append(el('div', { className: 'actions' }, [
            el('label', { className: 'small', text: 'Assignee ' }, [assignSelect]),
            deleteButton,
        ]));
    }
    return card;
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
            showMessage('Status updated', 'success');
            await loadTasks();
        } catch (error) {
            showMessage(error.message);
            select.value = task.status;
        }
    });
    return select;
}

// Assignee options = the project's members (managers cannot list all users)
function fillAssigneeSelect(select, currentAssignee) {
    select.replaceChildren(el('option', { text: 'Unassigned', attrs: { value: '' } }));
    for (const member of project.members) {
        const option = el('option', { text: member.username, attrs: { value: member.id } });
        if (currentAssignee && currentAssignee.id === member.id) option.selected = true;
        select.append(option);
    }
}

document.getElementById('create-task-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const assignee = document.getElementById('task-assignee').value;
    const body = {
        title: document.getElementById('task-title').value.trim(),
        priority: document.getElementById('task-priority').value,
        dueDate: document.getElementById('task-due').value || null,      // "2026-12-01" from <input type=date>
        assigneeId: assignee ? Number(assignee) : null,
    };
    try {
        await api(`/api/projects/${projectId}/tasks`, { method: 'POST', body });
        showMessage('Task created', 'success');
        event.target.reset();
        await loadProject();
    } catch (error) {
        showMessage(error.message);
    }
});

// ---------- Delete project (admin) ----------
document.getElementById('delete-project').addEventListener('click', async () => {
    if (!confirm(`Delete project "${project.name}" and all its tasks?`)) return;
    try {
        await api(`/api/projects/${projectId}`, { method: 'DELETE' });
        window.location.href = 'dashboard.html';
    } catch (error) {
        showMessage(error.message);
    }
});

// ---------- Start ----------
loadProject().catch(error => showMessage(error.message));