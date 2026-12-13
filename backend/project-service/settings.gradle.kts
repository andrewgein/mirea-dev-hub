rootProject.name = "project-service"

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")

include(":outbox")
project(":outbox").projectDir = file("../shared/outbox")

include(":grpc-contracts")
project(":grpc-contracts").projectDir = file("../shared")
