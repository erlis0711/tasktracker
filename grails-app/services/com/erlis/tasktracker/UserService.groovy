package com.erlis.tasktracker

import grails.gorm.transactions.ReadOnly
import grails.gorm.transactions.Transactional

@Transactional
class UserService {

    @ReadOnly
    List<User> list() {
        User.list(sort: 'username')
    }

    User setManager(Long userId, boolean manager) {
        User user = User.get(userId)
        if (!user) throw new NotFoundException("User $userId not found")
        Role role = Role.findByAuthority('ROLE_MANAGER')
        if (manager) {
            if (!UserRole.exists(user.id, role.id)) UserRole.create(user, role, true)
        } else {
            UserRole.remove(user, role)
        }
        user
    }
}
