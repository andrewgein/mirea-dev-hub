rootProject.name = "auth-service"

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")
