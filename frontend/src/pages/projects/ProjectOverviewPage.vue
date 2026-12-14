<script setup lang="ts">
import TransferProjectLink from './TransferProjectLink.vue'
import { computed } from 'vue'
import ImplementationStatusCard from './ImplementationStatusCard.vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { ArrowLeft, Building2, GitBranch, GitPullRequest, Settings2, UsersRound } from 'lucide-vue-next'
import { useProject } from '@/entities/project/project'
import { usePermissions } from '@/entities/access/access'
import { typeLabels, statusLabels, visibilityLabels } from '@/entities/project/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'

const route = useRoute()
const id = computed(() => String(route.params.id))
const { data: project, isLoading, error } = useProject(id)
const { hasPermission } = usePermissions(id)
const tabs = [
  { label: 'Обзор', suffix: '', icon: Building2 },
  { label: 'Репозитории', suffix: 'repositories', icon: GitBranch },
  { label: 'Требования', suffix: 'requirements', icon: GitPullRequest },
  { label: 'Заключения', suffix: 'assessments', icon: Building2 },
  { label: 'Внедрение', suffix: 'implementation', icon: Building2 },
  { label: 'Участники', suffix: 'members', icon: UsersRound },
  { label: 'Настройки', suffix: 'settings', icon: Settings2 },
] as const
const visibleTabs = computed(() => tabs.filter(tab => {
  if (tab.suffix === 'repositories') return hasPermission('READ_REPOSITORY')
  if (tab.suffix === 'members') return hasPermission('VIEW_MEMBERS')
  if (tab.suffix === 'settings') return hasPermission('EDIT_PROJECT') || hasPermission('ARCHIVE_PROJECT')
  return true
}))
const activeTab = computed(() => route.path.split('/').filter(Boolean)[2] ?? '')
const date = (value: string) => new Date(value).toLocaleDateString('ru-RU')
</script>

<template>
  <section class="space-y-6">
    <div v-if="isLoading" class="space-y-4"><Skeleton class="h-5 w-48" /><Skeleton class="h-24 w-full" /><Skeleton class="h-12 w-full" /></div>
    <Alert v-else-if="error" variant="destructive"><AlertTitle>Не удалось загрузить проект</AlertTitle><AlertDescription>{{ error.message }}</AlertDescription></Alert>
    <template v-else-if="project">
      <RouterLink class="inline-flex items-center gap-2 text-sm text-muted-foreground hover:text-foreground" to="/projects"><ArrowLeft class="size-4" /> К реестру проектов</RouterLink>
      <div class="space-y-2"><div class="flex flex-wrap items-center gap-2 text-sm text-muted-foreground"><span>{{ typeLabels[project.type] }}</span><span>·</span><span>{{ visibilityLabels[project.visibility] }}</span><Badge variant="secondary">{{ statusLabels[project.status] }}</Badge></div><h1 class="text-3xl font-semibold tracking-tight">{{ project.name }}</h1><p class="max-w-3xl whitespace-pre-wrap text-sm text-muted-foreground">{{ project.description || 'Описание проекта ещё не заполнено.' }}</p></div>
      <TransferProjectLink :project="project" />
      <Tabs :model-value="activeTab" class="w-full"><TabsList variant="line" class="w-full justify-start overflow-x-auto"><TabsTrigger v-for="tab in visibleTabs" :key="tab.suffix" :value="tab.suffix" as-child class="shrink-0"><RouterLink :to="tab.suffix ? `/projects/${id}/${tab.suffix}` : `/projects/${id}`"><component :is="tab.icon" class="mr-2 size-4" />{{ tab.label }}</RouterLink></TabsTrigger></TabsList></Tabs>
      <div class="grid min-w-0 items-start gap-6" :class="activeTab === 'repositories' ? 'grid-cols-1' : 'lg:grid-cols-[minmax(0,1.8fr)_minmax(280px,1fr)]'">
        <RouterView :key="id" />
        <div v-if="activeTab !== 'repositories'" class="min-w-0 space-y-4">
          <ImplementationStatusCard :project-id="id" />
          <Card><CardHeader><CardTitle as="h2" class="text-base">Информация о проекте</CardTitle></CardHeader><CardContent class="space-y-3 text-sm"><div><p class="text-muted-foreground">Создан</p><p>{{ date(project.createdAt) }}</p></div><div><p class="text-muted-foreground">Обновлён</p><p>{{ date(project.updatedAt) }}</p></div><div><p class="text-muted-foreground">UUID владельца</p><p class="break-all font-mono text-xs">{{ project.ownerId }}</p></div><div><p class="text-muted-foreground">UUID проекта</p><p class="break-all font-mono text-xs">{{ project.id }}</p></div></CardContent></Card>
        </div>
      </div>
    </template>
  </section>
</template>
