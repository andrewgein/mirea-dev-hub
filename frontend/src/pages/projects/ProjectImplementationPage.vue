<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { useImplementation } from '@/entities/implementation/implementation'
import { implementationStatusLabels } from '@/entities/implementation/types'
import { Badge } from '@/components/ui/badge'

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
const { data, isPending, error, refetch } = useImplementation(projectId)
</script>

<template>
  <section class="min-w-0 space-y-4">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <h2 class="text-lg font-semibold">Внедрение</h2>
      <div v-if="active !== 'history'" class="flex flex-wrap items-center gap-2 text-sm">
        <span class="text-muted-foreground">Текущая стадия</span>
        <span v-if="isPending" class="text-muted-foreground">Загрузка…</span>
        <button v-else-if="error" type="button" class="text-destructive hover:underline" @click="refetch()">Повторить загрузку</button>
        <Badge v-else-if="data" variant="secondary" class="whitespace-normal">{{ implementationStatusLabels[data.status] }}</Badge>
      </div>
    </div>
    <nav aria-label="Разделы внедрения" class="flex gap-5 overflow-x-auto border-b border-border">
      <RouterLink
        v-for="tab in tabs"
        :key="tab.id"
        :to="`${base}${tab.suffix}`"
        :aria-current="active === tab.id ? 'page' : undefined"
        class="shrink-0 border-b-2 px-1 pb-2 text-sm font-medium transition-colors hover:text-foreground"
        :class="active === tab.id ? 'border-foreground text-foreground' : 'border-transparent text-muted-foreground'"
      >{{ tab.label }}</RouterLink>
    </nav>
    <RouterView />
  </section>
</template>
