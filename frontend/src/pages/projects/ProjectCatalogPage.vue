<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowUpRight, FolderKanban, Globe2, Plus, Search, UsersRound } from 'lucide-vue-next'
import { useProjects } from '@/entities/project/project'
import { projectTypes, projectStatuses, typeLabels, statusLabels, visibilityLabels, type ProjectType, type ProjectStatus, type ProjectListParams } from '@/entities/project/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'

const route = useRoute()
const mine = computed(() => Boolean(route.meta.mine))
const path = computed(() => mine.value ? '/projects/owned' as const : '/projects' as const)
const search = ref('')
const typeFilter = ref<ProjectType | ''>('')
const statusFilter = ref<ProjectStatus | ''>('')
const page = ref(0)
const size = 20
watch([mine, typeFilter, statusFilter], () => { page.value = 0 })
const params = computed<ProjectListParams>(() => ({
  page: page.value, size,
  ...(!mine.value && typeFilter.value ? { type: typeFilter.value } : {}),
  ...(!mine.value && statusFilter.value ? { status: statusFilter.value } : {}),
}))
const { data, isLoading, error, refetch } = useProjects(path, params)
const projects = computed(() => (data.value?.content ?? []).filter(project => {
  const q = search.value.trim().toLocaleLowerCase()
  return (!q || project.name.toLocaleLowerCase().includes(q) || project.description.toLocaleLowerCase().includes(q))
    && (!mine.value || !typeFilter.value || project.type === typeFilter.value)
    && (!mine.value || !statusFilter.value || project.status === statusFilter.value)
}))
const totalPages = computed(() => data.value?.page.totalPages ?? 0)
watch(data, result => {
  if (result && page.value >= result.page.totalPages && page.value > 0) page.value = Math.max(0, result.page.totalPages - 1)
})
</script>

<template>
  <section class="space-y-6">
    <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
      <div class="space-y-2"><p class="text-sm font-medium text-primary">MIREA DevHub</p><h1 class="text-3xl font-semibold tracking-tight">{{ mine ? 'Мои проекты' : 'Реестр проектов' }}</h1><p class="text-muted-foreground">Студенческие разработки и статус их внедрения</p></div>
      <Button as-child class="gap-2"><RouterLink to="/projects/new"><Plus class="size-4" /> Новый проект</RouterLink></Button>
    </div>
    <Card><CardContent class="space-y-3 pt-6">
      <div class="grid gap-4 md:grid-cols-[minmax(240px,2fr)_repeat(2,minmax(150px,1fr))]">
        <div class="relative"><Search class="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" /><Input v-model="search" class="pl-9" aria-label="Поиск на странице" placeholder="Поиск на текущей странице" /></div>
        <select v-model="typeFilter" aria-label="Тип проекта" class="h-9 rounded-md border border-input bg-background px-3 text-sm"><option value="">Все типы</option><option v-for="item in projectTypes" :key="item" :value="item">{{ typeLabels[item] }}</option></select>
        <select v-model="statusFilter" aria-label="Статус проекта" class="h-9 rounded-md border border-input bg-background px-3 text-sm"><option value="">Все статусы</option><option v-for="item in projectStatuses" :key="item" :value="item">{{ statusLabels[item] }}</option></select>
      </div>
      <p class="text-xs text-muted-foreground">{{ mine ? 'Поиск и фильтры применяются к текущей странице.' : 'Фильтры типа и статуса применяются на сервере. Текстовый поиск — на текущей странице.' }}</p>
    </CardContent></Card>
    <div v-if="isLoading" class="grid gap-4 md:grid-cols-2 xl:grid-cols-3"><Skeleton v-for="i in 6" :key="i" class="h-44 w-full" /></div>
    <Alert v-else-if="error" variant="destructive"><AlertTitle>Не удалось загрузить проекты</AlertTitle><AlertDescription>{{ error.message }} <Button variant="outline" size="sm" @click="refetch()">Повторить</Button></AlertDescription></Alert>
    <div v-else-if="projects.length" class="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
      <Card v-for="project in projects" :key="project.id" class="transition-all hover:-translate-y-0.5 hover:shadow-md"><CardContent class="flex h-full flex-col space-y-3 p-5">
        <div class="flex items-center justify-between gap-3"><div class="grid size-10 place-items-center rounded-xl bg-primary/10 text-primary"><FolderKanban class="size-5" /></div><Badge variant="secondary">{{ statusLabels[project.status] }}</Badge></div>
        <RouterLink :to="`/projects/${project.id}`" class="flex items-center gap-1 font-semibold hover:text-primary">{{ project.name }}<ArrowUpRight class="size-4" /></RouterLink>
        <p class="line-clamp-3 min-h-15 text-sm text-muted-foreground">{{ project.description || 'Описание не заполнено.' }}</p>
        <div class="flex flex-wrap gap-4 border-t pt-3 text-xs text-muted-foreground"><span class="inline-flex items-center gap-1"><Globe2 class="size-3.5" />{{ visibilityLabels[project.visibility] }}</span><span class="inline-flex items-center gap-1"><UsersRound class="size-3.5" />{{ typeLabels[project.type] }}</span></div>
      </CardContent></Card>
    </div>
    <Card v-else><CardContent class="py-12 text-center text-muted-foreground">На текущей странице проекты не найдены.</CardContent></Card>
    <div v-if="data && !error" class="flex flex-wrap items-center justify-between gap-3 text-sm">
      <span class="text-muted-foreground">Всего по серверному запросу: {{ data.page.totalElements }}</span>
      <div v-if="totalPages > 0" class="flex items-center gap-3"><Button variant="outline" size="sm" :disabled="page === 0 || isLoading" @click="page--">Назад</Button><span>{{ page + 1 }} / {{ totalPages }}</span><Button variant="outline" size="sm" :disabled="page + 1 >= totalPages || isLoading" @click="page++">Далее</Button></div>
    </div>
  </section>
</template>
