package ru.mirea.dev.hub.controller.dto

data class CsrfResponse(
    val token: String,
    val headerName: String,
    val parameterName: String
)
