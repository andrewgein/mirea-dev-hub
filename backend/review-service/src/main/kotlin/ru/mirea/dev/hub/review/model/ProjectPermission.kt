package ru.mirea.dev.hub.model

enum class ProjectPermission {

    READ_PROJECT,
    EDIT_PROJECT,

    READ_REPOSITORY,
    WRITE_REPOSITORY,
    MANAGE_REPOSITORIES,

    VIEW_MEMBERS,
    MANAGE_MEMBERS,

    ARCHIVE_PROJECT,
    CHANGE_VISIBILITY
}
