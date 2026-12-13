rootProject.name = "notification-service"

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")
