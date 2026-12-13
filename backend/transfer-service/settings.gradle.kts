rootProject.name = "transfer-service"

include(":notifications")
project(":notifications").projectDir = file("../shared/notifications")

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")

include(":grpc-contracts")
project(":grpc-contracts").projectDir = file("../shared")

include(":outbox")
project(":outbox").projectDir = file("../shared/outbox")
