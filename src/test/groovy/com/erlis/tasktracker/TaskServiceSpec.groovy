package com.erlis.tasktracker

import grails.testing.gorm.DataTest
import grails.testing.services.ServiceUnitTest
import spock.lang.Specification

class TaskServiceSpec extends Specification implements ServiceUnitTest<TaskService>, DataTest {

    User alice
    User bob
    User jamie
    Task task

    def setupSpec() {
        mockDomains(User, Role, UserRole, Project, Task)   // in-memory GORM, no PostgreSQL needed
    }

    def setup() {
        service.projectService = new ProjectService()      // Spring does not inject beans in a test

        alice = new User(username: 'alice', password: 'secret').save(failOnError: true)
        bob   = new User(username: 'bob',   password: 'secret').save(failOnError: true)
        jamie = new User(username: 'jamie', password: 'secret').save(failOnError: true)

        Project project = new Project(name: 'Website')
        project.addToMembers(alice)
        project.addToMembers(bob)
        task = new Task(title: 'Design homepage', assignee: alice)
        project.addToTasks(task)
        project.save(failOnError: true, flush: true)
    }

    void "the assignee can change the status of their task"() {
        when:
        Task updated = service.updateStatus(task.id, 'DONE', alice, false)

        then:
        updated.status == TaskStatus.DONE
    }

    void "another member gets a ForbiddenException (which becomes 403)"() {
        when:
        service.updateStatus(task.id, 'DONE', bob, false)

        then:
        thrown(ForbiddenException)
        task.status == TaskStatus.TODO
    }

    void "an admin can change any task"() {
        expect:
        service.updateStatus(task.id, 'IN_PROGRESS', bob, true).status == TaskStatus.IN_PROGRESS
    }

    void "an unknown status is rejected"() {
        when:
        service.updateStatus(task.id, 'FINISHED', alice, false)

        then:
        thrown(IllegalArgumentException)
    }

    void "a non-member cannot see a project's tasks"() {
        when:
        service.listForProject(task.project.id, jamie, false)

        then:
        thrown(ForbiddenException)
    }
}