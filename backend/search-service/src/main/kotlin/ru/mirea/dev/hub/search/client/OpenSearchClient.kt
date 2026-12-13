package ru.mirea.dev.hub.client

import com.fasterxml.jackson.databind.JsonNode
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.ClassPathResource
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientResponseException
import org.springframework.web.server.ResponseStatusException
import ru.mirea.dev.hub.model.*
import java.util.UUID

@Component
class OpenSearchClient(
    private val openSearchRestClient: RestClient,
    @Value("\${opensearch.index.projects}") private val index: String
) {

    fun ensureIndexExists() {
        try {
            openSearchRestClient.head()
                .uri("/{index}", index)
                .retrieve()
                .toBodilessEntity()
            return
        } catch (exception: RestClientResponseException) {
            if (exception.statusCode.value() != 404) {
                throw exception
            }
        }

        val mapping = ClassPathResource("opensearch/projects-v1.json").inputStream.bufferedReader().use {
            it.readText()
        }

        try {
            openSearchRestClient.put()
                .uri("/{index}", index)
                .contentType(MediaType.APPLICATION_JSON)
                .body(mapping)
                .retrieve()
                .toBodilessEntity()
        } catch (exception: RestClientResponseException) {
            if (exception.statusCode.value() != 400 ||
                !exception.responseBodyAsString.contains("resource_already_exists_exception")
            ) {
                throw exception
            }
        }
    }

    fun upsertProject(projectId: UUID, data: Map<String, Any>) {
        upsertSection(projectId, "project", data)
    }

    fun upsertImplementation(projectId: UUID, data: Map<String, Any>) {
        upsertSection(projectId, "implementation", data)
    }

    private fun upsertSection(projectId: UUID, section: String, data: Map<String, Any>) {

        val script = """
            def current = ctx._source[params.section];

            if (
                current == null ||
                current.version < params.data.version
            ) {
                ctx._source[params.section] = params.data;
            } else {
                ctx.op = 'noop';
            }
        """.trimIndent()

        val request = mapOf(
            "scripted_upsert" to true,

            "script" to mapOf(
                "lang" to "painless",
                "source" to script,
                "params" to mapOf(
                    "section" to section,
                    "data" to data
                )
            ),

            "upsert" to mapOf(
                "projectId" to projectId.toString()
            )
        )

        openSearchRestClient.post()
            .uri("/{index}/_update/{id}?retry_on_conflict=5", index, projectId)
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .toBodilessEntity()
    }

    fun search(query: SearchQuery): List<SearchCandidate> {
        val filters = mutableListOf<Map<String, Any>>()

        filters += mapOf(
            "exists" to mapOf("field" to "project.version")
        )

        query.type?.let {
            filters += term("project.type", it.name)
        }

        query.status?.let {

            filters += term(
                "project.status",
                it.name
            )
        }

        query.ownerId?.let {
            filters += term("project.ownerId", it.toString())
        }

        query.implementationStatus?.let { status ->
            if (status == ImplementationStatus.NOT_REVIEWED) {
                filters += mapOf(
                    "bool" to mapOf(
                        "must_not" to listOf(
                            mapOf("exists" to mapOf("field" to "implementation.status"))
                        )
                    )
                )

            } else {
                filters += term("implementation.status", status.name)
            }
        }

        val must = if (query.query.isNullOrBlank()) {
            listOf(mapOf("match_all" to emptyMap<String, Any>()))
        } else {
            listOf(
                mapOf(
                    "multi_match" to mapOf(
                        "query" to query.query,

                        "fields" to listOf(
                            "project.name^4",
                            "project.name.ru^4",
                            "project.description",
                            "project.description.ru"
                        ),

                        "type" to "best_fields",

                        "fuzziness" to "AUTO"
                    )
                )
            )
        }

        val request = mapOf(
            "size" to MAX_CANDIDATES,
            "track_total_hits" to false,
            "_source" to listOf("implementation.status"),
            "query" to mapOf(
                "bool" to mapOf(
                    "must" to must,
                    "filter" to filters
                )
            ),
            "sort" to getSort(query.sort)
        )

        val response = requireNotNull(
            openSearchRestClient.post()
                .uri("/{index}/_search" + "?allow_partial_search_results=false", index)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(JsonNode::class.java)
        )

        if (response.path("timed_out").asBoolean()) {
            throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Search timed out")
        }

        val hits = response.path("hits").path("hits")
        check(hits.isArray)

        return hits.map { hit ->
            SearchCandidate(
                projectId = UUID.fromString(hit.path("_id").asText()),
                implementationStatus =
                    ImplementationStatus.valueOf(
                        hit.path("_source")
                            .path("implementation")
                            .path("status")
                            .asText("NOT_REVIEWED")
                    )
            )
        }
    }

    private fun term(field: String, value: String): Map<String, Any> =
        mapOf("term" to mapOf(field to value))

    private fun getSort(sort: SearchSort): List<Map<String, String>> {

        return when (sort) {

            SearchSort.RELEVANCE -> listOf(
                mapOf("_score" to "desc"),
                mapOf("project.createdAt" to "desc"),
                mapOf("projectId" to "asc")
            )

            SearchSort.NEWEST -> listOf(
                mapOf("project.createdAt" to "desc"),
                mapOf("projectId" to "asc")
            )

            SearchSort.OLDEST -> listOf(
                mapOf("project.createdAt" to "asc"),
                mapOf("projectId" to "asc")
            )
        }
    }

    companion object {
        // shortcut: scan at most 1,000 ranked candidates; use search_after for deeper authorized pagination.
        const val MAX_CANDIDATES = 1000
    }
}
