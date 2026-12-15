<script setup lang="ts">
import TransferProjectLink from './TransferProjectLink.vue'
import { computed, ref, watch } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { ClipboardCheck, Code, GitBranch, GitCommitHorizontal, GitPullRequest, Settings2, UsersRound } from 'lucide-vue-next'
import { useProject } from '@/entities/project/project'
import { usePermissions } from '@/entities/access/access'
import { canOpenProjectSettings, canReadReview } from '@/entities/access/policy'
import { useRoles } from '@/entities/session/roles'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Skeleton } from '@/components/ui/skeleton'

const route = useRoute()
const id = computed(() => String(route.params.id))
const { data: project, isLoading, error } = useProject(id)
const { hasPermission } = usePermissions(id)
const { isReviewer } = useRoles()
const canReviewProject = computed(() => canReadReview(hasPermission, isReviewer.value))
const descriptionExpanded = ref(false)
const descriptionPreview = 'Веб-платформа для поиска свободных аудиторий и'
const descriptionCanExpand = computed(() => (project.value?.description.length ?? 0) > descriptionPreview.length)
const displayedDescription = computed(() => {
  const description = project.value?.description ?? ''
  return descriptionCanExpand.value && !descriptionExpanded.value
    ? description.slice(0, descriptionPreview.length)
    : description
})
watch(id, () => { descriptionExpanded.value = false })
const tabs = [
  { label: 'Код', suffix: '', icon: Code },
  { label: 'Ветки', suffix: '', gitTab: 'branches', icon: GitBranch },
  { label: 'Коммиты', suffix: '', gitTab: 'commits', icon: GitCommitHorizontal },
  { label: 'Pull Requests', suffix: '', gitTab: 'pulls', icon: GitPullRequest },
  { label: 'Внедрение', suffix: 'implementation', icon: ClipboardCheck },
  { label: 'Участники', suffix: 'members', icon: UsersRound },
  { label: 'Настройки', suffix: 'settings', icon: Settings2 },
] as const
const visibleTabs = computed(() => tabs.filter(tab => {
  if ('gitTab' in tab) return hasPermission('READ_REPOSITORY')
  if (tab.suffix === 'members') return hasPermission('VIEW_MEMBERS')
  if (tab.suffix === 'settings') return canOpenProjectSettings(hasPermission)
  return true
}))
const activeTab = computed(() => route.path.split('/').filter(Boolean)[2] ?? '')
const gitTabs = ['branches', 'commits', 'pulls']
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
  if (tab.suffix === 'implementation' && !canReviewProject.value) {
    return { path: `${path}/implementation/history` }
  }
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
      <header class="min-w-0 space-y-4 sm:space-y-5 xl:grid xl:grid-cols-[minmax(0,1fr)_auto_minmax(0,1fr)] xl:items-center xl:gap-4 xl:space-y-0">
        <div class="min-w-0 space-y-1.5 xl:col-start-1 xl:row-start-1 xl:max-w-56">
          <h1 class="break-words text-lg font-semibold leading-tight tracking-tight [overflow-wrap:anywhere] sm:text-xl" :title="project.name">
            {{ project.name }}
          </h1>
          <div v-if="project.description" class="max-w-3xl space-y-1">
            <p
              id="project-description"
              class="whitespace-pre-line break-words text-sm leading-6 text-muted-foreground sm:text-base"
              :title="project.description"
            >
              {{ displayedDescription }}
            </p>
            <button
              v-if="descriptionCanExpand"
              type="button"
              class="text-xs font-medium text-primary hover:underline focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring"
              aria-controls="project-description"
              :aria-expanded="descriptionExpanded"
              @click="descriptionExpanded = !descriptionExpanded"
            >
              {{ descriptionExpanded ? 'Свернуть' : 'Показать больше' }}
            </button>
          </div>
        </div>
        <div class="-mx-4 min-w-0 touch-pan-x overscroll-x-contain overflow-x-auto border-b border-border [scrollbar-width:none] [-webkit-overflow-scrolling:touch] [&::-webkit-scrollbar]:hidden sm:mx-0 xl:col-start-2 xl:row-start-1 xl:mx-0">
          <nav class="flex w-max min-w-full items-center justify-center gap-1 px-4 text-sm sm:px-0" aria-label="Разделы проекта">
            <RouterLink
              v-for="tab in visibleTabs"
              :key="navigationValue(tab)"
              :to="navigationTarget(tab)"
              class="inline-flex h-11 shrink-0 items-center gap-2 whitespace-nowrap border-b-2 px-3 font-medium outline-none transition-colors focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-inset"
              :class="activeNavigation === navigationValue(tab) ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground hover:text-foreground'"
              :aria-current="activeNavigation === navigationValue(tab) ? 'page' : undefined"
            >
              <component :is="tab.icon" class="size-4 shrink-0" aria-hidden="true" />
              {{ !tab.suffix && !('gitTab' in tab) && !hasPermission('READ_REPOSITORY') ? 'Обзор' : tab.label }}
            </RouterLink>
          </nav>
        </div>
      </header>
      <TransferProjectLink :project="project" />
      <RouterView :key="id" />
    </template>
  </section>
</template>
