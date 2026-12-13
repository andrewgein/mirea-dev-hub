package ru.mirea.dev.hub.model

enum class TransferStep {
    LOCK_PROJECT,
    PREPARE,
    CHANGE_OWNER,
    UPDATE_ACCESS,
    TRANSFER_REPOSITORIES,
    FINISH,
    ABORT
}
