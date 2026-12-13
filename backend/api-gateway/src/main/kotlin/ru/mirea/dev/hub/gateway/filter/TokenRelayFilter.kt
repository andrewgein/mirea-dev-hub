package ru.mirea.dev.hub.gateway.filter

import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.cloud.gateway.filter.GlobalFilter
import org.springframework.cloud.gateway.route.Route
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils
import org.springframework.core.Ordered
import org.springframework.http.HttpHeaders
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono
import ru.mirea.dev.hub.gateway.service.SessionTokenService

@Component
class TokenRelayFilter(
    private val sessionTokenService: SessionTokenService
) : GlobalFilter, Ordered {
    override fun filter(exchange: ServerWebExchange, chain: GatewayFilterChain): Mono<Void> {
        val route = exchange.getAttribute<Route>(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR)

        val sanitizedRequest = exchange.request.mutate()
            .headers {
                it.remove(HttpHeaders.AUTHORIZATION)
                it.remove(HttpHeaders.COOKIE)

                it.remove("X-CSRF-TOKEN")
                it.remove("X-XSRF-TOKEN")

                it.remove("X-Internal-Key")

                it.remove("Sudo")
                it.remove("X-WEBAUTH-USER")
                it.remove("X-WEBAUTH-EMAIL")
            }
            .build()

        if (route?.id == "auth-register") {
            return chain.filter(exchange.mutate().request(sanitizedRequest).build())
        }

        return sessionTokenService.getAccessToken(exchange)
            .flatMap { token ->

                val request = sanitizedRequest.mutate()
                    .headers { it.setBearerAuth(token.tokenValue) }
                    .build()

                chain.filter(exchange.mutate().request(request).build())
            }
    }

    override fun getOrder(): Int = -100

}
