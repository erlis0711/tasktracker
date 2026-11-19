package com.erlis.tasktracker

import grails.gorm.transactions.ReadOnly
import grails.gorm.transactions.Transactional
import java.time.LocalDate

@Transactional
class TaskService {

    ProjectService projectService

    @ReadOnly
    List<Task> myTasks(User user) {
        Task.findAllByAssignee(user, [sort: 'dueDate'])
    }

    @ReadOnly
    List<Task> listForProject(Long projectId, User user, boolean isAdmin) {
        Project project = projectService.getFor(projectId, user, isAdmin)  // throws 403/404 for us
        Task.findAllByProject(project, [sort: 'id'])
    }

    @ReadOnly
    Task getFor(Long id, User user, boolean isAdmin) {
        Task task = find(id)
        projectService.getFor(task.project.id, user, isAdmin)   // must be in the project or admin
        task
    }

    Task create(Long projectId, Map data, User user, boolean isAdmin) {
        Project project = projectService.getFor(projectId, user, isAdmin)
        Task task = new Task(
                project: project,
                title: data.title,
                description: data.description,
                priority: data.priority ? Priority.valueOf(data.priority as String) : Priority.MEDIUM,
                dueDate: data.dueDate ? LocalDate.parse(data.dueDate as String) : null
        )
        if (data.assigneeId) {
            task.assignee = memberOf(project, data.assigneeId as Long)
        }
        project.addToTasks(task)
        task.save()
        task
    }

    Task assign(Long taskId, Long userId, User user, boolean isAdmin) {
        Task task = getFor(taskId, user, isAdmin)
        task.assignee = userId ? memberOf(task.project, userId) : null
        task.save()
        task
    }

    Task updateStatus(Long taskId, String status, User user, boolean isAdmin) {
        Task task = find(taskId)
        if (!isAdmin && task.assignee?.id != user.id) {
            throw new ForbiddenException("Only the assignee can change the status of this task")
        }
        task.status = TaskStatus.valueOf(status)   // IllegalArgumentException if the value is wrong
        task.save()
        task
    }

    void delete(Long taskId, User user, boolean isAdmin) {
        Task task = getFor(taskId, user, isAdmin)
        task.project.removeFromTasks(task)
        task.delete()
    }

    private User memberOf(Project project, Long userId) {
        User assignee = User.get(userId)
        if (!assignee) throw new NotFoundException("User $userId not found")
        if (!projectService.isMember(project, assignee)) {
            throw new IllegalArgumentException("User ${assignee.username} is not a member of this project")
        }
        assignee
    }

    private Task find(Long id) {
        Task task = Task.get(id)
        if (!task) throw new NotFoundException("Task $id not found")
        task
    }
}
