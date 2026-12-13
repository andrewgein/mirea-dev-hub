package ru.mirea.dev.hub.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import java.net.http.HttpClient
import java.time.Duration

@Configuration
class GiteaConfig {

    @Bean
    fun giteaRestClient(properties: GiteaProperties): RestClient {
        val httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build()

        val factory = JdkClientHttpRequestFactory(httpClient)
        factory.setReadTimeout(Duration.ofSeconds(10))

        return RestClient.builder()
            .baseUrl(properties.baseUrl.trimEnd('/') + "/api/v1")
            .requestFactory(factory)
            .build()
    }
}
