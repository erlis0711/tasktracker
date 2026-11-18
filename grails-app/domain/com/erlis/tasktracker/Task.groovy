package com.erlis.tasktracker

import java.time.LocalDate

class Task {

    String title
    String description
    TaskStatus status = TaskStatus.TODO
    Priority priority = Priority.MEDIUM
    LocalDate dueDate         // just a day, no time
    User assignee
    Date dateCreated
    Date lastUpdated

    static belongsTo = [project: Project]

    static constraints = {
        title nullable: false, blank: false, maxSize: 200
        status nullable: false
        priority nullable: false
        project nullable: false
        description nullable: true, maxSize: 2000
        dueDate nullable: true
        assignee nullable: true
    }
}
