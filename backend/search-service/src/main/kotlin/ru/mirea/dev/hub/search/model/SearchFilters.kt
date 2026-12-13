package ru.mirea.dev.hub.model

enum class ProjectType {
    COURSEWORK,
    GRADUATION_WORK,
    HACKATHON,
    RESEARCH,
    PERSONAL,
    OTHER
}

enum class ProjectStatus {
    IN_DEVELOPMENT,
    SUSPENDED,
    COMPLETED,
    ARCHIVED
}

enum class ImplementationStatus {
    NOT_REVIEWED,
    UNDER_REVIEW,
    CHANGES_REQUIRED,
    READY_FOR_PILOT,
    PILOT_IMPLEMENTATION,
    IMPLEMENTED,
    REJECTED
}

enum class SearchSort {
    RELEVANCE,
    NEWEST,
    OLDEST
}
