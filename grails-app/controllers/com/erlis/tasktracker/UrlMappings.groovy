package com.erlis.tasktracker

class UrlMappings {
    static mappings = {
        // Users
        get    "/api/me"(controller: 'user', action: 'me')
        get    "/api/users"(controller: 'user', action: 'index')
        put    "/api/users/$id/manager"(controller: 'user', action: 'grantManager')
        delete "/api/users/$id/manager"(controller: 'user', action: 'revokeManager')

        // Projects
        get    "/api/projects"(controller: 'project', action: 'index')
        post   "/api/projects"(controller: 'project', action: 'save')
        get    "/api/projects/$id"(controller: 'project', action: 'show')
        delete "/api/projects/$id"(controller: 'project', action: 'delete')
        post   "/api/projects/$id/members"(controller: 'project', action: 'addMember')
        delete "/api/projects/$id/members/$userId"(controller: 'project', action: 'removeMember')

        // Tasks
        get    "/api/projects/$projectId/tasks"(controller: 'task', action: 'listForProject')
        post   "/api/projects/$projectId/tasks"(controller: 'task', action: 'save')
        get    "/api/tasks"(controller: 'task', action: 'index')
        get    "/api/tasks/$id"(controller: 'task', action: 'show')
        put    "/api/tasks/$id/assignee"(controller: 'task', action: 'assign')
        patch  "/api/tasks/$id/status"(controller: 'task', action: 'updateStatus')
        delete "/api/tasks/$id"(controller: 'task', action: 'delete')

        "/"(controller: 'application', action: 'index')
        "500"(view: '/error')
        "404"(view: '/notFound')
    }
}