<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, RouterView, useRoute } from 'vue-router'
import { ArrowLeft, Building2, GitBranch, GitPullRequest, Settings2, UsersRound } from 'lucide-vue-next'
import { useProject } from '../../entities/project/project'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs'

const route = useRoute()
const id = String(route.params.id)
const { data: project, isLoading, error } = useProject(id)

const tabs = [
  { label: 'Обзор', suffix: '', icon: Building2 },
  { label: 'Репозитории', suffix: 'repositories', icon: GitBranch },
  { label: 'Требования', suffix: 'requirements', icon: GitPullRequest },
  { label: 'Заключения', suffix: 'assessments', icon: Building2 },
  { label: 'Внедрение', suffix: 'implementation', icon: Building2 },
  { label: 'Участники', suffix: 'members', icon: UsersRound },
  { label: 'Настройки', suffix: 'settings', icon: Settings2 },
] as const

const activeTab = computed(() => {
  const suffix = route.path.split('/').at(-1)
  return suffix === id ? '' : suffix
})
</script>

<template>
  <section class="space-y-6">
    <div v-if="isLoading" class="space-y-6">
      <Skeleton class="h-5 w-48" />
      <Skeleton class="h-24 w-full" />
      <Skeleton class="h-12 w-full" />
      <div class="grid gap-6 lg:grid-cols-[minmax(0,1.8fr)_minmax(280px,1fr)]">
        <Skeleton class="h-64 w-full" />
        <Skeleton class="h-64 w-full" />
      </div>
    </div>

    <Alert v-else-if="error" variant="destructive">
      <AlertTitle>Не удалось загрузить проект</AlertTitle>
      <AlertDescription>{{ error.message }}</AlertDescription>
    </Alert>

    <template v-else-if="project">
      <RouterLink
        class="inline-flex items-center gap-2 text-sm text-muted-foreground transition-colors hover:text-foreground"
        to="/projects"
      >
        <ArrowLeft class="size-4" aria-hidden="true" />
        К реестру проектов
      </RouterLink>

      <div class="flex flex-col justify-between gap-5 sm:flex-row sm:items-end">
        <div class="space-y-2">
          <div class="flex flex-wrap items-center gap-2 text-sm text-muted-foreground">
            <span>{{ project.type ?? 'Дипломная работа' }}</span>
            <span aria-hidden="true">·</span>
            <span>{{ project.status ?? 'В разработке' }}</span>
            <span aria-hidden="true">·</span>
            <span>{{ project.visibility ?? 'Виден университету' }}</span>
          </div>
          <h1 class="text-3xl font-semibold tracking-tight">{{ project.name }}</h1>
          <p class="max-w-3xl text-sm leading-6 text-muted-foreground">
            {{ project.description || 'Описание проекта ещё не заполнено.' }}
          </p>
        </div>
        <Badge class="w-fit gap-1.5 border-amber-200 bg-amber-50 text-amber-800 hover:bg-amber-50">
          <span class="size-1.5 rounded-full bg-amber-500" aria-hidden="true" />
          {{ project.implementationStatus ?? 'На рассмотрении' }}
        </Badge>
      </div>

      <Tabs :model-value="activeTab" class="w-full">
        <TabsList variant="line" class="w-full justify-start overflow-x-auto">
          <TabsTrigger
            v-for="tab in tabs"
            :key="tab.suffix"
            :value="tab.suffix"
            as-child
            class="shrink-0"
          >
            <RouterLink :to="tab.suffix ? `/projects/${id}/${tab.suffix}` : `/projects/${id}`">
              <component :is="tab.icon" class="mr-2 size-4" aria-hidden="true" />
              {{ tab.label }}
            </RouterLink>
          </TabsTrigger>
        </TabsList>
      </Tabs>

      <div class="grid items-start gap-6 lg:grid-cols-[minmax(0,1.8fr)_minmax(280px,1fr)]">
        <RouterView />
        <Card>
          <CardHeader>
            <CardTitle as="h2" class="text-base">Путь внедрения</CardTitle>
          </CardHeader>
          <CardContent>
            <ol class="space-y-5">
              <li class="flex items-center gap-3 text-sm text-muted-foreground">
                <span class="grid size-5 place-items-center rounded-full bg-emerald-100 text-emerald-700">✓</span>
                Не рассматривался
              </li>
              <li class="flex items-center gap-3 text-sm font-medium text-foreground">
                <span class="grid size-5 place-items-center rounded-full border-2 border-primary bg-primary/10">
                  <span class="size-2 rounded-full bg-primary" />
                </span>
                На рассмотрении
              </li>
              <li class="flex items-center gap-3 text-sm text-muted-foreground">
                <span class="size-5 rounded-full border-2 border-border" />
                Готов к пилоту
              </li>
              <li class="flex items-center gap-3 text-sm text-muted-foreground">
                <span class="size-5 rounded-full border-2 border-border" />
                Пилотное внедрение
              </li>
              <li class="flex items-center gap-3 text-sm text-muted-foreground">
                <span class="size-5 rounded-full border-2 border-border" />
                Внедрён
              </li>
            </ol>
          </CardContent>
        </Card>
      </div>
    </template>
  </section>
</template>
