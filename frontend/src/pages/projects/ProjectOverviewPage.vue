<script setup lang="ts">
import TransferProjectLink from './TransferProjectLink.vue'
import { computed } from 'vue'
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
      <div data-project-toolbar="compact" class="flex min-w-0 items-stretch gap-3 border-b border-border sm:gap-4">
        <div class="flex w-[clamp(7.5rem,24%,15rem)] shrink-0 flex-col justify-center pr-3 sm:pr-4">
          <h1 class="truncate text-xl font-semibold leading-6" :title="project.name">{{ project.name }}</h1>
          <p v-if="project.description" class="truncate text-xs leading-4 text-muted-foreground" :title="project.description">{{ project.description }}</p>
        </div>
        <nav class="flex min-w-0 flex-1 items-center gap-3 overflow-x-auto text-sm [scrollbar-width:none] [&::-webkit-scrollbar]:hidden sm:gap-4" aria-label="Разделы проекта">
          <RouterLink
            v-for="tab in visibleTabs"
            :key="navigationValue(tab)"
            :to="navigationTarget(tab)"
            class="inline-flex shrink-0 items-center gap-1 whitespace-nowrap border-b-2 px-1 pb-3 pt-1 font-medium transition-colors"
            :class="activeNavigation === navigationValue(tab) ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground hover:text-foreground'"
            :aria-current="activeNavigation === navigationValue(tab) ? 'page' : undefined"
          >
            <component :is="tab.icon" class="size-4 shrink-0" />
            {{ !tab.suffix && !('gitTab' in tab) && !hasPermission('READ_REPOSITORY') ? 'Обзор' : tab.label }}
          </RouterLink>
        </nav>
      </div>
      <TransferProjectLink :project="project" />
      <RouterView :key="id" />
    </template>
  </section>
</template>
