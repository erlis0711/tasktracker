package com.erlis.tasktracker

import grails.gorm.transactions.ReadOnly
import grails.gorm.transactions.Transactional

@Transactional
class ProjectService {

    @ReadOnly
    List<Project> listFor(User user, boolean isAdmin) {
        if (isAdmin) {
            return Project.list(sort: 'name')
        }
        Project.where { members { id == user.id } }.list(sort: 'name')
    }

    @ReadOnly
    Project getFor(Long id, User user, boolean isAdmin) {
        Project project = find(id)
        if (!isAdmin && !isMember(project, user)) {
            throw new ForbiddenException("You are not a member of this project")
        }
        project
    }

    Project create(String name, String description) {
        Project project = new Project(name: name, description: description)
        project.save()
        project
    }

    void delete(Long id) {
        find(id).delete()
    }

    Project addMember(Long projectId, Long userId) {
        Project project = find(projectId)
        User user = User.get(userId)
        if (!user) throw new NotFoundException("User $userId not found")
        project.addToMembers(user)
        project.save()
        project
    }

    Project removeMember(Long projectId, Long userId) {
        Project project = find(projectId)
        User user = User.get(userId)
        if (!user) throw new NotFoundException("User $userId not found")
        project.removeFromMembers(user)
        // tasks of this project that were assigned to them become unassigned
        Task.findAllByProjectAndAssignee(project, user).each { it.assignee = null }
        project.save()
        project
    }

    boolean isMember(Project project, User user) {
        project.members?.any { it.id == user.id }
    }

    private Project find(Long id) {
        Project project = Project.get(id)
        if (!project) throw new NotFoundException("Project $id not found")
        project
    }
}
