package ru.mirea.dev.hub.exception

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.client.RestClientException

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(RestClientException::class)
    fun handleGiteaError(): ProblemDetail {
        return ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_GATEWAY,
            "Gitea is unavailable or rejected the request"
        )
    }
}
