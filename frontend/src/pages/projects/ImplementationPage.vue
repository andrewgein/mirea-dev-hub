<script setup lang="ts">
import { Milestone } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <PlaceholderCard
    :icon="Milestone"
    title="История внедрения"
    description="Стадии проекта и история переходов будут загружены из implementation-service."
  />
</template>
