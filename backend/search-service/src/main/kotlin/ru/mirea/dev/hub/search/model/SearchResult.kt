package ru.mirea.dev.hub.model

data class SearchResult(
    val projects: List<SearchProject>,
    val hasNext: Boolean
)
