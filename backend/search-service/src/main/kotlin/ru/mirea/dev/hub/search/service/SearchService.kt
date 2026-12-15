package ru.mirea.dev.hub.service

import org.springframework.stereotype.Service
import ru.mirea.dev.hub.client.OpenSearchClient
import ru.mirea.dev.hub.client.ProjectClient
import ru.mirea.dev.hub.model.SearchProject
import ru.mirea.dev.hub.model.SearchQuery
import ru.mirea.dev.hub.model.SearchResult

@Service
class SearchService(
    private val openSearchClient: OpenSearchClient,
    private val projectClient: ProjectClient
) {

    fun search(query: SearchQuery, token: String): SearchResult {
        val candidates = openSearchClient.search(query)
        val result = mutableListOf<SearchProject>()
        var skipped = 0

        for (batch in candidates.chunked(100)) {

            val projects = projectClient.findVisible(projectIds = batch.map { it.projectId }, token = token, scope = query.scope)
                .associateBy {
                    it.id
                }

            for (candidate in batch) {
                val project = projects[candidate.projectId] ?: continue

                if (!matchesFilters(project, query)) {
                    continue
                }

                if (skipped < query.offset) {
                    skipped++
                    continue
                }

                result += project.copy(implementationStatus = candidate.implementationStatus)

                if (result.size > query.limit) {
                    return SearchResult(projects = result.take(query.limit), hasNext = true)
                }
            }
        }

        return SearchResult(projects = result, hasNext = false)
    }

    private fun matchesFilters(project: SearchProject, query: SearchQuery): Boolean {
        return (query.type == null || query.type == project.type) &&
                (query.status == null || query.status == project.status) &&
                (query.ownerId == null || query.ownerId == project.ownerId)
    }
}
