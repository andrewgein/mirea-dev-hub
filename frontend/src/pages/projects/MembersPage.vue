<script setup lang="ts">
import { UsersRound } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <PlaceholderCard
    :icon="UsersRound"
    title="Участники проекта"
    description="Состав команды и роли участников будут загружены из access-service."
  />
</template>
