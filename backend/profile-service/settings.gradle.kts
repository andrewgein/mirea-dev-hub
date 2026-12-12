rootProject.name = "profile-service"

include(":kafka-contracts")
project(":kafka-contracts").projectDir = file("../shared/kafka-contracts")
