rootProject.name = "implementation-service"

include(":notifications")
project(":notifications").projectDir = file("../shared/notifications")

include(":grpc-contracts")
project(":grpc-contracts").projectDir = file("../shared")

include(":outbox")
project(":outbox").projectDir = file("../shared/outbox")

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")
