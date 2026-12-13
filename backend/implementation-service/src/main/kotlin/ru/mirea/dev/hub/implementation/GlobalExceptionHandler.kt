package ru.mirea.dev.hub.exception

import org.springframework.dao.DataIntegrityViolationException
import org.springframework.dao.OptimisticLockingFailureException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(OptimisticLockingFailureException::class, DataIntegrityViolationException::class)
    fun handleConflict(): ProblemDetail {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Implementation state update conflict")
    }

}
