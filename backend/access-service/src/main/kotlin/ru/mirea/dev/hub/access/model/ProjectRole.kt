package ru.mirea.dev.hub.model

enum class ProjectRole(
    val permissions: Set<ProjectPermission>
) {

    VIEWER(setOf(
            ProjectPermission.READ_PROJECT,
            ProjectPermission.READ_REPOSITORY,
            ProjectPermission.VIEW_MEMBERS
        )
    ),

    DEVELOPER(
        VIEWER.permissions + setOf(
            ProjectPermission.WRITE_REPOSITORY
        )
    ),

    MAINTAINER(
        DEVELOPER.permissions + setOf(
            ProjectPermission.EDIT_PROJECT,
            ProjectPermission.MANAGE_REPOSITORIES
        )
    )
}
