<script setup lang="ts">
import { Building2 } from 'lucide-vue-next'
import PlaceholderCard from '../../shared/ui/PlaceholderCard.vue'
</script>

<template>
  <section class="space-y-6">
    <div>
      <h1 class="text-3xl font-semibold tracking-tight">Подразделения</h1>
      <p class="mt-2 text-muted-foreground">Структура РТУ МИРЭА</p>
    </div>
    <PlaceholderCard
      :icon="Building2"
      title="Организационная структура"
      description="Дерево подразделений будет загружено из organization-service."
    />
  </section>
</template>
