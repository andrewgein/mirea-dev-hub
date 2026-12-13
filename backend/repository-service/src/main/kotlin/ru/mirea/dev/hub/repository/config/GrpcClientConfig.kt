package ru.mirea.dev.hub.config

import io.grpc.ManagedChannel
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.mirea.dev.hub.client.InternalGrpcClient
import ru.mirea.dev.hub.grpc.access.AccessRpcGrpc
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc

@Configuration
class GrpcClientConfig {

    @Bean(destroyMethod = "shutdownNow")
    fun accessChannel(
        @Value("\${grpc.client.access.address}") address: String,
        @Value("\${grpc.client.access.internal-key}") internalKey: String
    ): ManagedChannel {
        return InternalGrpcClient.createChannel(address, internalKey)
    }

    @Bean
    fun accessStub(@Qualifier("accessChannel") channel: ManagedChannel): AccessRpcGrpc.AccessRpcBlockingStub {
        return AccessRpcGrpc.newBlockingStub(channel)
    }

    @Bean(destroyMethod = "shutdownNow")
    fun projectChannel(
        @Value("\${grpc.client.project.address}") address: String,
        @Value("\${grpc.client.project.internal-key}") internalKey: String
    ): ManagedChannel {
        return InternalGrpcClient.createChannel(address, internalKey)
    }

    @Bean
    fun projectStub(@Qualifier("projectChannel") channel: ManagedChannel): ProjectRpcGrpc.ProjectRpcBlockingStub {
        return ProjectRpcGrpc.newBlockingStub(channel)
    }
}
