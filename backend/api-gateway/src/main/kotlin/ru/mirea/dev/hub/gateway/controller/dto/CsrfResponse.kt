package ru.mirea.dev.hub.gateway.controller.dto

data class CsrfResponse(
    val token: String,
    val headerName: String,
    val parameterName: String
)
