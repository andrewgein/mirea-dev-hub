<script setup lang="ts">
import TransferProjectLink from './TransferProjectLink.vue'
import { computed } from 'vue'
import ImplementationStatusCard from './ImplementationStatusCard.vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { ClipboardCheck, Code, GitBranch, GitCommitHorizontal, GitPullRequest, CircleDot, Settings2, UsersRound } from 'lucide-vue-next'
import { useProject } from '@/entities/project/project'
import { usePermissions } from '@/entities/access/access'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Skeleton } from '@/components/ui/skeleton'

const route = useRoute()
const id = computed(() => String(route.params.id))
const { data: project, isLoading, error } = useProject(id)
const { hasPermission } = usePermissions(id)
const tabs = [
  { label: 'Код', suffix: '', icon: Code },
  { label: 'Ветки', suffix: '', gitTab: 'branches', icon: GitBranch },
  { label: 'Коммиты', suffix: '', gitTab: 'commits', icon: GitCommitHorizontal },
  { label: 'Issues', suffix: '', gitTab: 'issues', icon: CircleDot },
  { label: 'Pull Requests', suffix: '', gitTab: 'pulls', icon: GitPullRequest },
  { label: 'Внедрение', suffix: 'implementation', icon: ClipboardCheck },
  { label: 'Участники', suffix: 'members', icon: UsersRound },
  { label: 'Настройки', suffix: 'settings', icon: Settings2 },
] as const
const visibleTabs = computed(() => tabs.filter(tab => {
  if ('gitTab' in tab) return hasPermission('READ_REPOSITORY')
  if (tab.suffix === 'members') return hasPermission('VIEW_MEMBERS')
  if (tab.suffix === 'settings') return hasPermission('EDIT_PROJECT') || hasPermission('ARCHIVE_PROJECT')
  return true
}))
const activeTab = computed(() => route.path.split('/').filter(Boolean)[2] ?? '')
const gitTabs = ['branches', 'commits', 'issues', 'pulls']
const activeNavigation = computed(() => {
  if (activeTab.value) return activeTab.value
  const value = route.query.tab
  return typeof value === 'string' && gitTabs.includes(value) && hasPermission('READ_REPOSITORY') ? value : 'code'
})
const showProjectSidebar = computed(() => activeNavigation.value === 'code' && !route.query.path)

type ProjectTab = typeof tabs[number]
function navigationValue(tab: ProjectTab) {
  return 'gitTab' in tab ? tab.gitTab : tab.suffix || 'code'
}
function navigationTarget(tab: ProjectTab) {
  const path = `/projects/${encodeURIComponent(id.value)}`
  if (tab.suffix) return { path: `${path}/${tab.suffix}` }
  // Retain the selected repository/ref when switching between Git views.
  const repository = typeof route.query.repository === 'string' ? route.query.repository : undefined
  const ref = typeof route.query.ref === 'string' ? route.query.ref : undefined
  return { path, query: { repository, ref, tab: 'gitTab' in tab ? tab.gitTab : undefined } }
}
</script>

<template>
  <section class="space-y-6">
    <div v-if="isLoading" class="space-y-4"><Skeleton class="h-5 w-48" /><Skeleton class="h-24 w-full" /><Skeleton class="h-12 w-full" /></div>
    <Alert v-else-if="error" variant="destructive"><AlertTitle>Не удалось загрузить проект</AlertTitle><AlertDescription>{{ error.message }}</AlertDescription></Alert>
    <template v-else-if="project">
      <nav class="flex min-w-0 items-center gap-5 overflow-x-auto border-b border-border text-sm" aria-label="Разделы проекта">
        <RouterLink
          v-for="tab in visibleTabs"
          :key="navigationValue(tab)"
          :to="navigationTarget(tab)"
          class="inline-flex shrink-0 items-center gap-1 whitespace-nowrap border-b-2 px-1 pb-3 pt-1 font-medium transition-colors"
          :class="activeNavigation === navigationValue(tab) ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground hover:text-foreground'"
          :aria-current="activeNavigation === navigationValue(tab) ? 'page' : undefined"
        >
          <component :is="tab.icon" class="mr-2 size-4" />
          {{ !tab.suffix && !('gitTab' in tab) && !hasPermission('READ_REPOSITORY') ? 'Обзор' : tab.label }}
        </RouterLink>
      </nav>
      <div class="space-y-1">
        <h1 class="text-2xl font-semibold tracking-tight">{{ project.name }}</h1>
        <p v-if="project.description" class="max-w-3xl whitespace-pre-wrap text-sm text-muted-foreground">{{ project.description }}</p>
      </div>
      <TransferProjectLink :project="project" />
      <div class="grid min-w-0 items-start gap-6" :class="showProjectSidebar ? 'lg:grid-cols-[minmax(0,1.8fr)_minmax(280px,1fr)]' : 'grid-cols-1'">
        <RouterView :key="id" />
        <div v-if="showProjectSidebar" class="min-w-0 space-y-4">
          <ImplementationStatusCard :project-id="id" />
        </div>
      </div>
    </template>
  </section>
</template>
