package ru.mirea.dev.hub.client

import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder
import io.grpc.Metadata
import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.stub.AbstractStub
import io.grpc.stub.MetadataUtils
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

object InternalGrpcClient {
    fun createChannel(address: String, internalKey: String): ManagedChannel {

        val headers = Metadata().apply {
            put(Metadata.Key.of("x-internal-key", Metadata.ASCII_STRING_MARSHALLER), internalKey)
        }

        return ManagedChannelBuilder
            .forTarget(address)
            .usePlaintext()
            .intercept(MetadataUtils.newAttachHeadersInterceptor(headers))
            .build()
    }

    fun <T : AbstractStub<T>> withBearer(stub: T, token: String): T {
        val headers = Metadata().apply {
            put(Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER), "Bearer $token")
        }

        return stub.withInterceptors(MetadataUtils.newAttachHeadersInterceptor(headers))
    }

    fun <T> execute(block: () -> T): T {
        try {
            return block()
        } catch (exception: StatusRuntimeException) {
            val status = when (exception.status.code) {
                Status.Code.NOT_FOUND -> HttpStatus.NOT_FOUND
                Status.Code.INVALID_ARGUMENT -> HttpStatus.BAD_REQUEST
                Status.Code.PERMISSION_DENIED -> HttpStatus.FORBIDDEN
                Status.Code.DEADLINE_EXCEEDED -> HttpStatus.GATEWAY_TIMEOUT
                Status.Code.UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED

                Status.Code.FAILED_PRECONDITION,
                Status.Code.ABORTED,
                Status.Code.ALREADY_EXISTS -> HttpStatus.CONFLICT

                else -> HttpStatus.SERVICE_UNAVAILABLE
            }

            throw ResponseStatusException(status, "Internal service request failed", exception)
        }
    }
}

