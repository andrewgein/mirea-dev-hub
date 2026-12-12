package ru.mirea.dev.hub.config

import io.grpc.ManagedChannel
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import ru.mirea.dev.hub.client.InternalGrpcClient
import ru.mirea.dev.hub.grpc.profile.ProfileRpcGrpc
import ru.mirea.dev.hub.grpc.project.ProjectRpcGrpc

@Configuration
class GrpcClientConfig {

    @Bean(destroyMethod = "shutdownNow")
    fun projectChannel(
        @Value("\${grpc.client.project.address}") address: String,
        @Value("\${grpc.client.project.internal-key}") internalKey: String
    ): ManagedChannel =
        InternalGrpcClient.createChannel(address, internalKey)

    @Bean(destroyMethod = "shutdownNow")
    fun profileChannel(
        @Value("\${grpc.client.profile.address}") address: String,
        @Value("\${grpc.client.profile.internal-key}") internalKey: String
    ): ManagedChannel =
        InternalGrpcClient.createChannel(address, internalKey)

    @Bean
    fun projectStub(@Qualifier("projectChannel") channel: ManagedChannel): ProjectRpcGrpc.ProjectRpcBlockingStub =
        ProjectRpcGrpc.newBlockingStub(channel)

    @Bean
    fun profileStub(@Qualifier("profileChannel") channel: ManagedChannel): ProfileRpcGrpc.ProfileRpcBlockingStub = 
        ProfileRpcGrpc.newBlockingStub(channel)

}
