<script setup lang="ts">
import { ListChecks } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <PlaceholderCard
    :icon="ListChecks"
    title="Требования"
    description="Требования к проекту, отправленные pull request и решения экспертов будут показаны здесь."
  />
</template>
