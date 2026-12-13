<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'

import { ArrowUpRight, FolderKanban, Globe2, Plus, Search, UsersRound } from 'lucide-vue-next'
import { useProjects } from '../../entities/project/project'

import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'

const route = useRoute()
const search = ref('')
const typeFilter = ref('')
const statusFilter = ref('')
const { data, isLoading, error } = useProjects(route.meta.mine ? '/projects/owned' : '/projects')

const projects = computed(() => {
  if (!data.value) return []
  return Array.isArray(data.value) ? data.value : data.value.content
})

const filteredProjects = computed(() =>
  projects.value.filter((project) => {
    const query = search.value.trim().toLocaleLowerCase()
    const matchesSearch =
      !query ||
      project.name.toLocaleLowerCase().includes(query) ||
      project.description?.toLocaleLowerCase().includes(query)
    const matchesType = !typeFilter.value || project.type === typeFilter.value
    const matchesStatus = !statusFilter.value || project.status === statusFilter.value
    return matchesSearch && matchesType && matchesStatus
  }),
)

const types = computed(() => [...new Set(projects.value.map((project) => project.type).filter(Boolean))])
const statuses = computed(() => [...new Set(projects.value.map((project) => project.status).filter(Boolean))])
</script>

<template>
  <section class="space-y-6">
    <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
      <div class="space-y-2">
        <p class="text-sm font-medium text-primary">MIREA DevHub</p>
        <h1 class="text-3xl font-semibold tracking-tight">
          {{ route.meta.mine ? 'Мои проекты' : 'Реестр проектов' }}
        </h1>
        <p class="text-muted-foreground">
          Студенческие разработки и статус их внедрения
        </p>
      </div>
      <Button as-child class="gap-2">
        <RouterLink to="/projects/new">
          <Plus class="size-4" aria-hidden="true" />
          Новый проект
        </RouterLink>
      </Button>
    </div>

    <Card>
      <CardContent class="grid gap-4 pt-6 md:grid-cols-[minmax(240px,2fr)_repeat(2,minmax(150px,1fr))]">
        <div class="relative">
          <Search
            class="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground"
            aria-hidden="true"
          />
          <Input
            v-model="search"
            class="pl-9"
            aria-label="Поиск проектов"
            placeholder="Название или описание"
          />
        </div>
        <select
          v-model="typeFilter"
          aria-label="Фильтр по типу"
          class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm shadow-xs outline-none transition-colors focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          <option value="">Все типы</option>
          <option v-for="type in types" :key="type" :value="type">{{ type }}</option>
        </select>
        <select
          v-model="statusFilter"
          aria-label="Фильтр по статусу"
          class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm shadow-xs outline-none transition-colors focus-visible:ring-3 focus-visible:ring-ring/50"
        >
          <option value="">Все статусы</option>
          <option v-for="status in statuses" :key="status" :value="status">{{ status }}</option>
        </select>
      </CardContent>
    </Card>

    <div v-if="isLoading" class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
      <Card v-for="index in 6" :key="index">
        <CardContent class="space-y-4 p-5">
          <Skeleton class="h-5 w-28" />
          <Skeleton class="h-6 w-3/4" />
          <Skeleton class="h-4 w-full" />
          <Skeleton class="h-4 w-2/3" />
        </CardContent>
      </Card>
    </div>

    <Alert v-else-if="error" variant="destructive">
      <AlertTitle>Не удалось загрузить проекты</AlertTitle>
      <AlertDescription>{{ error.message }}</AlertDescription>
    </Alert>

    <div v-else-if="filteredProjects.length" class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
      <Card
        v-for="project in filteredProjects"
        :key="project.id"
        class="group transition-all hover:-translate-y-0.5 hover:shadow-md"
      >
        <CardContent class="flex h-full flex-col p-5">
          <div class="flex items-start justify-between gap-3">
            <div class="grid size-10 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary">
              <FolderKanban class="size-5" aria-hidden="true" />
            </div>
            <Badge variant="secondary">{{ project.status ?? 'В разработке' }}</Badge>
          </div>

          <RouterLink
            class="mt-5 flex items-center gap-1 font-semibold tracking-tight hover:text-primary"
            :to="`/projects/${project.id}`"
          >
            {{ project.name }}
            <ArrowUpRight
              class="size-4 opacity-0 transition-opacity group-hover:opacity-100"
              aria-hidden="true"
            />
          </RouterLink>
          <p class="mt-2 line-clamp-3 min-h-15 text-sm leading-6 text-muted-foreground">
            {{ project.description || 'Описание проекта ещё не заполнено.' }}
          </p>

          <div class="mt-auto flex flex-wrap items-center gap-x-4 gap-y-2 border-t pt-4 text-xs text-muted-foreground">
            <span class="inline-flex items-center gap-1.5">
              <Globe2 class="size-3.5" aria-hidden="true" />
              {{ project.visibility ?? 'Университету' }}
            </span>
            <span class="inline-flex items-center gap-1.5">
              <UsersRound class="size-3.5" aria-hidden="true" />
              {{ project.ownerUsername ? `@${project.ownerUsername}` : project.type ?? 'Проект' }}
            </span>
          </div>
        </CardContent>
      </Card>
    </div>

    <Card v-else>
      <CardContent class="flex min-h-64 flex-col items-center justify-center gap-3 p-8 text-center">
        <span class="grid size-12 place-items-center rounded-full bg-muted">
          <FolderKanban class="size-6 text-muted-foreground" aria-hidden="true" />
        </span>
        <h2 class="font-semibold">Проекты не найдены</h2>
        <p class="max-w-sm text-sm text-muted-foreground">
          Попробуйте изменить поисковый запрос или создайте новый проект.
        </p>
        <Button v-if="!route.meta.mine" as-child variant="outline" class="mt-2 gap-2">
          <RouterLink to="/projects/new">
            <Plus class="size-4" aria-hidden="true" />
            Создать проект
          </RouterLink>
        </Button>
      </CardContent>
    </Card>
  </section>
</template>
