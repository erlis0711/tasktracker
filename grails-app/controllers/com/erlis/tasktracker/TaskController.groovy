package com.erlis.tasktracker

import grails.plugin.springsecurity.annotation.Secured

class TaskController extends ApiController {

    static responseFormats = ['json']

    TaskService taskService

    @Secured('isAuthenticated()')
    def index() {                                   // GET /api/tasks  (my tasks)
        renderJson(taskService.myTasks(currentUser()).collect { JsonMapper.task(it) })
    }

    @Secured('isAuthenticated()')
    def listForProject(Long projectId) {            // GET /api/projects/5/tasks
        renderJson(taskService.listForProject(projectId, currentUser(), isAdmin()).collect { JsonMapper.task(it) })
    }

    @Secured('isAuthenticated()')
    def show(Long id) {                             // GET /api/tasks/7
        renderJson(JsonMapper.task(taskService.getFor(id, currentUser(), isAdmin())))
    }

    @Secured(['ROLE_ADMIN', 'ROLE_MANAGER'])
    def save(Long projectId) {                      // POST /api/projects/5/tasks
        Task task = taskService.create(projectId, request.JSON as Map, currentUser(), isAdmin())
        if (task.hasErrors()) return renderValidationErrors(task)
        renderJson(JsonMapper.task(task), 201)
    }

    @Secured(['ROLE_ADMIN', 'ROLE_MANAGER'])
    def assign(Long id) {                           // PUT /api/tasks/7/assignee  {"userId": 3}
        Long userId = request.JSON.userId as Long
        renderJson(JsonMapper.task(taskService.assign(id, userId, currentUser(), isAdmin())))
    }

    @Secured('isAuthenticated()')
    def updateStatus(Long id) {                     // PATCH /api/tasks/7/status  {"status": "DONE"}
        String status = request.JSON.status as String
        renderJson(JsonMapper.task(taskService.updateStatus(id, status, currentUser(), isAdmin())))
    }

    @Secured(['ROLE_ADMIN', 'ROLE_MANAGER'])
    def delete(Long id) {                           // DELETE /api/tasks/7
        taskService.delete(id, currentUser(), isAdmin())
        render status: 204
    }
}