package com.erlis.tasktracker

import grails.gorm.transactions.Transactional

class BootStrap {
    def init = {
        seed()
    }

    @Transactional
    void seed() {
        if (User.count() > 0) return

        Role admin = new Role(authority: 'ROLE_ADMIN').save(failOnError: true)
        Role manager = new Role(authority: 'ROLE_MANAGER').save(failOnError: true)
        Role member = new Role(authority: 'ROLE_USER').save(failOnError: true)

        User boss = new User(username: 'admin', password: 'admin123').save(failOnError: true)
        User alice = new User(username: 'alice', password: 'alice123').save(failOnError: true)
        User bob = new User(username: 'bob', password: 'bob123').save(failOnError: true)

        UserRole.create(boss, admin, true)
        UserRole.create(boss, member, true)
        UserRole.create(alice, member, true)
        UserRole.create(alice, manager, true)
        UserRole.create(bob, member, true)

        Project website = new Project(name: 'Website', description: 'Company website redesign')
        website.addToMembers(alice)
        website.addToMembers(bob)
        website.addToTasks(new Task(title: 'Design homepage', assignee: alice, priority: Priority.HIGH,
                dueDate: LocalDate.now().plusDays(7)))
        website.addToTasks(new Task(title: 'Write About page', assignee: bob))
        website.save(failOnError: true)

        Project mobile = new Project(name: 'Mobile app', description: 'First version of the app')
        mobile.addToMembers(alice)
        mobile.addToTasks(new Task(title: 'Set up project', assignee: alice, status: TaskStatus.IN_PROGRESS))
        mobile.save(failOnError: true, flush: true)
    }

    def destroy = {
    }
    def grailsApplication

/*    def init = { servletContext ->
        def plugins = grailsApplication.mainContext.getBean('pluginManager').allPlugins*.name
        println ">>> Attached plugins: ${plugins} <<<"
    }
*/
}