package ru.mirea.dev.hub.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Duration

@Configuration
class OpenSearchConfig {

    @Bean
    fun openSearchRestClient(@Value("\${opensearch.url}") url: String): RestClient {
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build()

        val factory = JdkClientHttpRequestFactory(httpClient)

        factory.setReadTimeout(Duration.ofSeconds(10))

        return RestClient.builder()
            .baseUrl(url.trimEnd('/'))
            .requestFactory(factory)
            .build()
    }
}
