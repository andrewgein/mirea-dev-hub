<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'

const route = useRoute()
const projectId = computed(() => String(route.params.id ?? ''))
const base = computed(() => `/projects/${encodeURIComponent(projectId.value)}/implementation`)
const active = computed(() => {
  const part = route.path.split('/').filter(Boolean)[3]
  return part === 'assessments' || part === 'history' ? part : 'requirements'
})
const tabs = [
  { id: 'requirements', label: 'Требования', suffix: '' },
  { id: 'assessments', label: 'Заключения', suffix: '/assessments' },
  { id: 'history', label: 'Стадия и история', suffix: '/history' },
] as const
</script>

<template>
  <section class="min-w-0 space-y-4">
    <nav aria-label="Разделы внедрения" class="flex gap-5 overflow-x-auto border-b border-border">
      <RouterLink
        v-for="tab in tabs"
        :key="tab.id"
        :to="`${base}${tab.suffix}`"
        :aria-current="active === tab.id ? 'page' : undefined"
        class="shrink-0 border-b-2 px-1 pb-2 text-sm font-medium transition-colors hover:text-foreground"
        :class="active === tab.id ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground'"
      >{{ tab.label }}</RouterLink>
    </nav>
    <RouterView />
  </section>
</template>
