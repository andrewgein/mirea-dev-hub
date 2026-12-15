package ru.mirea.dev.hub.exception

import org.slf4j.LoggerFactory
import org.springframework.web.client.RestClientResponseException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.client.RestClientException

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(RestClientException::class)
    fun handleGiteaError(exception: RestClientException): ProblemDetail {

        if (exception is RestClientResponseException) {
            log.warn("Gitea HTTP {}: {}", exception.statusCode.value(), exception.responseBodyAsString.take(2000))
        } else {
            log.warn("Gitea connection failed", exception)
        }

        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Gitea is unavailable or rejected the request")
    }
}
