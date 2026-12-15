<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { usePermissions } from '@/entities/access/access'
import { canReadReview } from '@/entities/access/policy'
import { useRoles } from '@/entities/session/roles'

const route = useRoute()
const projectId = computed(() => String(route.params.id ?? ''))
const { hasPermission } = usePermissions(projectId)
const { isReviewer } = useRoles()
const canReviewProject = computed(() => canReadReview(hasPermission, isReviewer.value))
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
const visibleTabs = computed(() => tabs.filter(tab => tab.id === 'history' || canReviewProject.value))
</script>

<template>
  <section class="min-w-0 space-y-4">
    <nav aria-label="Разделы внедрения" class="flex gap-5 overflow-x-auto border-b border-border">
      <RouterLink
        v-for="tab in visibleTabs"
        :key="tab.id"
        :to="`${base}${tab.suffix}`"
        :aria-current="active === tab.id ? 'page' : undefined"
        class="shrink-0 border-b-2 px-1 pb-2 text-sm font-medium transition-colors hover:text-foreground"
        :class="active === tab.id ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground'"
      >{{ tab.id === 'history' && !canReviewProject ? 'Стадия внедрения' : tab.label }}</RouterLink>
    </nav>
    <RouterView />
  </section>
</template>
