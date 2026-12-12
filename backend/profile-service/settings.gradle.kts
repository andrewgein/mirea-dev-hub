rootProject.name = "profile-service"

include(":grpc-contracts")
project(":grpc-contracts").projectDir = file("../shared")

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")
