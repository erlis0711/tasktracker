package com.erlis.tasktracker

class Project {
    String name
    String description
    Date dateCreated

    static hasMany = [members: User, tasks: Task]

    static constraints = {
        name nullable: false, blank: false, unique: true, maxSize: 100
        description nullable: true, maxSize: 1000
    }

    static mapping = {
        tasks cascade: 'all-delete-orphan'
    }
}
