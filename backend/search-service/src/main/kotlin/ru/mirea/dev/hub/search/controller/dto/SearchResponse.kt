package ru.mirea.dev.hub.controller.dto

import ru.mirea.dev.hub.model.SearchResult

data class SearchResponse(
    val projects: List<SearchProjectResponse>,
    val hasNext: Boolean,
    val nextOffset: Int?

) {
    companion object {
        fun from(result: SearchResult, offset: Int) =
            SearchResponse(
                projects = result.projects.map { SearchProjectResponse.from(it) },
                hasNext = result.hasNext,
                nextOffset = if (result.hasNext) {
                    offset + result.projects.size
                } else {
                    null
                }
            )
    }
}
