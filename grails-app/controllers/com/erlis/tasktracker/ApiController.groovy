package com.erlis.tasktracker

import grails.converters.JSON
import grails.plugin.springsecurity.SpringSecurityService
import grails.plugin.springsecurity.SpringSecurityUtils

import java.time.format.DateTimeParseException

abstract class ApiController {

    SpringSecurityService springSecurityService

    protected User currentUser() {
        springSecurityService.currentUser as User
    }

    protected boolean isAdmin() {
        SpringSecurityUtils.ifAllGranted('ROLE_ADMIN')
    }

    protected void renderJson(Object body, int status = 200) {
        response.status = status
        render(body as JSON)
    }

    protected void renderValidationErrors(Object domain) {
        renderJson([error : 'Validation failed',
                    fields: domain.errors.fieldErrors.collect { [field: it.field, code: it.code] }], 422)
    }

    // Grails calls these automatically when an action throws that exception type
    def handleForbidden(ForbiddenException e) { renderJson([error: e.message], 403) }

    def handleNotFound(NotFoundException e) { renderJson([error: e.message], 404) }

    def handleBadRequest(IllegalArgumentException e) { renderJson([error: e.message], 400) }

    def handleBadDate(DateTimeParseException e) { renderJson([error: 'Dates must look like 2026-12-01'], 400) }
}
