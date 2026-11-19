package com.erlis.tasktracker

class JsonMapper {

    static Map user(User u) {
        u ? [id: u.id, username: u.username] : null
    }

    static Map project(Project p) {
        [id         : p.id,
         name       : p.name,
         description: p.description,
         members    : (p.members ?: []).sort { it.username }.collect { user(it) },
         taskCount  : p.tasks?.size() ?: 0]
    }

    static Map task(Task t) {
        [id         : t.id,
         title      : t.title,
         description: t.description,
         status     : t.status.name(),
         priority   : t.priority.name(),
         dueDate    : t.dueDate?.toString(),
         project    : [id: t.project.id, name: t.project.name],
         assignee   : user(t.assignee)]
    }
}
