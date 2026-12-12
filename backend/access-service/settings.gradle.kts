rootProject.name = "access-service"

include(":grpc-contracts")
project(":grpc-contracts").projectDir = file("../shared")

include(":outbox")
project(":outbox").projectDir = file("../shared/outbox")
