<script setup lang="ts">
import { GitBranch } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <PlaceholderCard
    :icon="GitBranch"
    title="Репозитории"
    description="Список репозиториев и управление Git будут доступны здесь."
  />
</template>
