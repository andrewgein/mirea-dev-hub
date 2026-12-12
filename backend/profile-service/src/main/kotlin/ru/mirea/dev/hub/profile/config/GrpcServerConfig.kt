package ru.mirea.dev.hub.profile.config

import io.grpc.*
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.net.InetSocketAddress
import java.security.MessageDigest

@Configuration
class GrpcServerConfig {

    companion object {

        val AUTHORIZATION: Context.Key<String> = Context.key("authorization")

        private val AUTHORIZATION_HEADER = Metadata.Key.of(
            "authorization",
            Metadata.ASCII_STRING_MARSHALLER
        )

        private val INTERNAL_KEY_HEADER = Metadata.Key.of(
            "x-internal-key",
            Metadata.ASCII_STRING_MARSHALLER
        )
    }

    @Bean(initMethod = "start", destroyMethod = "shutdownNow")
    fun grpcServer(
        services: List<BindableService>,
        @Value("\${grpc.server.host:127.0.0.1}") host: String,
        @Value("\${grpc.server.port}") port: Int,
        @Value("\${grpc.server.internal-key}") internalKey: String
    ): Server {

        require(internalKey.length >= 32)
        val builder = NettyServerBuilder
            .forAddress(InetSocketAddress(host, port))
            .intercept(authenticationInterceptor(internalKey))

        services.forEach { builder.addService(it) }
        return builder.build()
    }

    private fun authenticationInterceptor(internalKey: String): ServerInterceptor {
        return object : ServerInterceptor {
            override fun <ReqT, RespT> interceptCall(
                call: ServerCall<ReqT, RespT>,
                headers: Metadata,
                next: ServerCallHandler<ReqT, RespT>
            ): ServerCall.Listener<ReqT> {

                val providedKey = headers.get(INTERNAL_KEY_HEADER)

                val valid = providedKey != null &&
                    MessageDigest.isEqual(providedKey.toByteArray(), internalKey.toByteArray())

                if (!valid) {
                    call.close(Status.UNAUTHENTICATED, Metadata())
                    return object : ServerCall.Listener<ReqT>() {}
                }

                val authorization = headers.get(AUTHORIZATION_HEADER)

                val context = if (authorization != null) {
                    Context.current().withValue(AUTHORIZATION, authorization)
                } else {
                    Context.current()
                }

                return Contexts.interceptCall(context, call, headers, next)
            }
        }
    }
}
