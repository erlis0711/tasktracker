package com.erlis.tasktracker

import grails.plugin.springsecurity.annotation.Secured

class UserController extends ApiController {

    static responseFormats = ['json']

    UserService userService

    @Secured('isAuthenticated()')
    def me() {                                      // GET /api/me
        User user = currentUser()
        renderJson(JsonMapper.user(user) + [roles: user.authorities*.authority.sort()])
    }

    @Secured('ROLE_ADMIN')
    def index() {                                   // GET /api/users
        renderJson(userService.list().collect { u ->
            JsonMapper.user(u) + [roles: u.authorities*.authority.sort()]
        })
    }

    @Secured('ROLE_ADMIN')
    def grantManager(Long id) {                     // PUT /api/users/3/manager
        renderJson(JsonMapper.user(userService.setManager(id, true)))
    }

    @Secured('ROLE_ADMIN')
    def revokeManager(Long id) {                    // DELETE /api/users/3/manager
        renderJson(JsonMapper.user(userService.setManager(id, false)))
    }
}