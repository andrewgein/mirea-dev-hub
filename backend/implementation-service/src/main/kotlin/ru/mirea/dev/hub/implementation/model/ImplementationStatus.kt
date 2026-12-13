package ru.mirea.dev.hub.model

enum class ImplementationStatus {

    NOT_REVIEWED,
    UNDER_REVIEW,
    CHANGES_REQUIRED,
    READY_FOR_PILOT,
    PILOT_IMPLEMENTATION,
    IMPLEMENTED,
    REJECTED;

    fun canTransitionTo(target: ImplementationStatus): Boolean {
        return target in allowedTransitions()
    }

    fun allowedTransitions(): Set<ImplementationStatus> {
        return when (this) {
            NOT_REVIEWED -> setOf(UNDER_REVIEW)
            UNDER_REVIEW -> setOf(CHANGES_REQUIRED, READY_FOR_PILOT, REJECTED)
            CHANGES_REQUIRED -> setOf(UNDER_REVIEW)
            READY_FOR_PILOT -> setOf(PILOT_IMPLEMENTATION, CHANGES_REQUIRED)
            PILOT_IMPLEMENTATION -> setOf(IMPLEMENTED, CHANGES_REQUIRED)
            REJECTED -> setOf(UNDER_REVIEW)
            IMPLEMENTED -> emptySet()
        }
    }

    fun requiresComment(): Boolean {
        return this in setOf(CHANGES_REQUIRED, REJECTED)
    }

}
