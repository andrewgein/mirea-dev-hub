<script setup lang="ts">
import { ClipboardCheck } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <PlaceholderCard
    :icon="ClipboardCheck"
    title="Экспертные заключения"
    description="Оценки и рекомендации экспертов по проекту будут показаны здесь."
  />
</template>
