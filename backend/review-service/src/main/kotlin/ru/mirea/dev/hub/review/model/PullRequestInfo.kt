package ru.mirea.dev.hub.model

data class PullRequestInfo(
    val number: Long,
    val title: String,
    val state: String,
    val merged: Boolean,
    val headRef: String,
    val baseRef: String
)
