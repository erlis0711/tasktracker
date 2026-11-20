package com.erlis.tasktracker

import grails.plugin.springsecurity.annotation.Secured

class ProjectController extends ApiController {

    static responseFormats = ['json']

    ProjectService projectService

    @Secured('isAuthenticated()')
    def index() {                                   // GET /api/projects
        renderJson(projectService.listFor(currentUser(), isAdmin()).collect { JsonMapper.project(it) })
    }

    @Secured('isAuthenticated()')
    def show(Long id) {                             // GET /api/projects/5
        renderJson(JsonMapper.project(projectService.getFor(id, currentUser(), isAdmin())))
    }

    @Secured('ROLE_ADMIN')
    def save() {                                    // POST /api/projects
        def body = request.JSON
        Project project = projectService.create(body.name as String, body.description as String)
        if (project.hasErrors()) return renderValidationErrors(project)
        renderJson(JsonMapper.project(project), 201)
    }

    @Secured('ROLE_ADMIN')
    def delete(Long id) {                           // DELETE /api/projects/5
        projectService.delete(id)
        render status: 204
    }

    @Secured('ROLE_ADMIN')
    def addMember(Long id) {                        // POST /api/projects/5/members  {"userId": 2}
        Long userId = request.JSON.userId as Long
        renderJson(JsonMapper.project(projectService.addMember(id, userId)))
    }

    @Secured('ROLE_ADMIN')
    def removeMember(Long id, Long userId) {        // DELETE /api/projects/5/members/2
        renderJson(JsonMapper.project(projectService.removeMember(id, userId)))
    }
}