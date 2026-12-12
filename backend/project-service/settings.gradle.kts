rootProject.name = "project-service"

include(":outbox")
project(":outbox").projectDir = file("../shared/outbox")

include(":grpc-contracts")
project(":grpc-contracts").projectDir = file("../shared")
