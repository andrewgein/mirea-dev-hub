<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { ArrowUpRight, FolderKanban, Globe2, Plus, Search, UsersRound } from 'lucide-vue-next'
import { projectApi } from '@/entities/project/api'
import { projectTypes, projectStatuses, typeLabels, statusLabels, visibilityLabels, type ProjectType, type ProjectStatus, type ProjectVisibility } from '@/entities/project/types'
import { implementationStatusLabels, type ImplementationStatus } from '@/entities/implementation/types'
import { useSession } from '@/entities/session/session'
import { searchApi } from '@/entities/search/api'
import { searchSortLabels, type SearchParams, type SearchSort } from '@/entities/search/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'

const route = useRoute()
const mine = computed(() => Boolean(route.meta.mine))
const globalSearch = computed(() => Boolean(route.meta.globalSearch))
const { data: session, isPending: sessionPending, error: sessionError, refetch: refetchSession } = useSession()
const canSeeAllProjects = computed(() =>
  session.value?.roles.some(role => role === 'TEACHER' || role === 'EXPERT' || role === 'ADMIN') ?? false,
)
const ownedView = computed(() => !globalSearch.value && (mine.value || Boolean(session.value && !canSeeAllProjects.value)))
const search = ref('')
const query = ref('')
const typeFilter = ref<ProjectType | ''>('')
const statusFilter = ref<ProjectStatus | ''>('')
const implementationFilter = ref<ImplementationStatus | ''>('')
const sort = ref<SearchSort>('RELEVANCE')
const implementationStatuses = Object.keys(implementationStatusLabels) as ImplementationStatus[]
const sorts = Object.keys(searchSortLabels) as SearchSort[]
const page = ref(0)
const size = 20
const offsets = ref<number[]>([0])
let timer: ReturnType<typeof setTimeout> | undefined
watch(search, value => {
  clearTimeout(timer)
  timer = setTimeout(() => { query.value = value.trim().slice(0, 255) }, 350)
})
onScopeDispose(() => clearTimeout(timer))

// The unfiltered owned list comes from PostgreSQL, even before indexing.
const directOwned = computed(() => ownedView.value && !search.value.trim() && !query.value && !typeFilter.value && !statusFilter.value && !implementationFilter.value && sort.value === 'RELEVANCE')
watch([mine, globalSearch, ownedView, query, typeFilter, statusFilter, implementationFilter, sort, directOwned, () => session.value?.id], () => {
  page.value = 0
  offsets.value = [0]
}, { flush: 'sync' })
const offset = computed(() => offsets.value[page.value] ?? 0)
const params = computed<SearchParams>(() => ({
  q: query.value || undefined,
  type: typeFilter.value || undefined,
  status: statusFilter.value || undefined,
  implementationStatus: implementationFilter.value || undefined,
  ownerId: ownedView.value ? session.value?.id : undefined,
  sort: sort.value,
  offset: offset.value,
  limit: size,
}))
const searchQuery = useQuery({
  queryKey: computed(() => ['projects', 'search', session.value?.id, params.value]),
  queryFn: () => searchApi.searchProjects(params.value),
  enabled: computed(() => !directOwned.value && !sessionPending.value && (!ownedView.value || Boolean(session.value?.id)) && search.value.trim().slice(0, 255) === query.value),
  staleTime: 0,
})
const ownedQuery = useQuery({
  queryKey: computed(() => ['projects', '/projects/owned', { ownerId: session.value?.id, page: page.value, size }]),
  queryFn: () => projectApi.getOwned({ page: page.value, size }),
  enabled: directOwned,
})
const projects = computed(() => directOwned.value ? ownedQuery.data.value?.content ?? [] : searchQuery.data.value?.projects ?? [])
const waitingForInput = computed(() => search.value.trim().slice(0, 255) !== query.value)
const isLoading = computed(() => directOwned.value ? sessionPending.value || ownedQuery.isPending.value : waitingForInput.value || sessionPending.value || searchQuery.isPending.value)
const error = computed(() => directOwned.value ? ownedQuery.error.value : (mine.value ? sessionError.value : null) ?? searchQuery.error.value)
const fetching = computed(() => directOwned.value ? ownedQuery.isFetching.value : searchQuery.isFetching.value)
const totalPages = computed(() => ownedQuery.data.value?.page.totalPages ?? 0)
const nextOffset = computed(() => searchQuery.data.value?.nextOffset ?? null)
const capped = computed(() => !directOwned.value && Boolean(searchQuery.data.value?.hasNext) && nextOffset.value !== null && nextOffset.value > 999)
const hasNext = computed(() => directOwned.value ? page.value + 1 < totalPages.value : Boolean(searchQuery.data.value?.hasNext) && nextOffset.value !== null && nextOffset.value <= 999 && nextOffset.value > offset.value)
watch(() => ownedQuery.data.value, result => {
  if (directOwned.value && result && page.value >= result.page.totalPages && page.value > 0) page.value = Math.max(0, result.page.totalPages - 1)
})
function nextPage() {
  if (!hasNext.value || fetching.value || isLoading.value) return
  if (!directOwned.value) {
    if (nextOffset.value === null) return
    offsets.value = [...offsets.value.slice(0, page.value + 1), nextOffset.value]
  }
  page.value++
}
function previousPage() { if (page.value > 0 && !fetching.value) page.value-- }
function reset() {
  clearTimeout(timer)
  search.value = ''; query.value = ''; typeFilter.value = ''; statusFilter.value = ''; implementationFilter.value = ''; sort.value = 'RELEVANCE'
  page.value = 0; offsets.value = [0]
}
function retry() {
  if (directOwned.value) void ownedQuery.refetch()
  else if (mine.value && !session.value?.id) void refetchSession()
  else void searchQuery.refetch()
}
function visibilityLabel(value: string) { return visibilityLabels[value as ProjectVisibility] ?? value }
function implementationLabel(project: (typeof projects.value)[number]) {
  return 'implementationStatus' in project ? implementationStatusLabels[project.implementationStatus] : null
}
</script>

<template>
  <section class="space-y-7">
    <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
      <div class="space-y-2"><p v-if="!globalSearch" class="text-xs font-medium uppercase tracking-wide text-muted-foreground">MIREA DevHub</p><h1 class="text-2xl font-semibold tracking-tight">{{ globalSearch ? 'Поиск проектов' : ownedView ? 'Мои проекты' : 'Реестр проектов' }}</h1><p v-if="!globalSearch" class="text-sm text-muted-foreground">Студенческие разработки и статус их внедрения</p></div>
      <Button v-if="!globalSearch" as-child class="gap-2"><RouterLink to="/projects/new"><Plus class="size-4" /> Новый проект</RouterLink></Button>
    </div>
    <Card><CardContent class="space-y-4 pt-5">
      <div class="relative"><Search class="absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" /><Input v-model="search" maxlength="255" class="pl-9" aria-label="Поиск проектов" placeholder="Название или описание проекта" /></div>
      <div class="grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <select v-model="typeFilter" aria-label="Тип проекта" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option value="">Все типы</option><option v-for="item in projectTypes" :key="item" :value="item">{{ typeLabels[item] }}</option></select>
        <select v-model="statusFilter" aria-label="Статус проекта" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option value="">Все статусы</option><option v-for="item in projectStatuses" :key="item" :value="item">{{ statusLabels[item] }}</option></select>
        <select v-model="implementationFilter" aria-label="Стадия внедрения" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option value="">Все стадии внедрения</option><option v-for="item in implementationStatuses" :key="item" :value="item">{{ implementationStatusLabels[item] }}</option></select>
        <select v-model="sort" aria-label="Сортировка" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm"><option v-for="item in sorts" :key="item" :value="item">{{ searchSortLabels[item] }}</option></select>
      </div>
      <div class="flex justify-end"><Button variant="ghost" size="sm" @click="reset">Сбросить фильтры</Button></div>
    </CardContent></Card>
    <Alert v-if="error" variant="destructive"><AlertTitle>Не удалось загрузить проекты</AlertTitle><AlertDescription>{{ error.message }} <Button variant="outline" size="sm" @click="retry">Повторить</Button></AlertDescription></Alert>
    <div v-else-if="isLoading" class="grid gap-4 md:grid-cols-2 xl:grid-cols-3"><Skeleton v-for="i in 6" :key="i" class="h-44 w-full" /></div>
    <div v-else-if="projects.length" class="grid gap-3 md:grid-cols-2 xl:grid-cols-3">
      <Card v-for="project in projects" :key="project.id" class="transition-colors hover:border-primary/30"><CardContent class="flex h-full flex-col space-y-3 p-5">
        <div class="flex items-center justify-between gap-3"><div class="grid size-9 place-items-center rounded-md bg-primary/10 text-primary"><FolderKanban class="size-4" /></div><Badge variant="secondary">{{ statusLabels[project.status] }}</Badge></div>
        <RouterLink :to="`/projects/${project.id}`" class="flex items-center gap-1 font-semibold hover:text-primary">{{ project.name }}<ArrowUpRight class="size-4" /></RouterLink>
        <p class="line-clamp-3 min-h-15 text-sm text-muted-foreground">{{ project.description || 'Описание не заполнено.' }}</p>
        <p v-if="implementationLabel(project)" class="text-xs text-muted-foreground">Внедрение: {{ implementationLabel(project) }}</p>
        <div class="mt-auto flex flex-wrap gap-4 border-t border-border/70 pt-3 text-xs text-muted-foreground"><span class="inline-flex items-center gap-1"><Globe2 class="size-3.5" />{{ visibilityLabel(project.visibility) }}</span><span class="inline-flex items-center gap-1"><UsersRound class="size-3.5" />{{ typeLabels[project.type] }}</span></div>
      </CardContent></Card>
    </div>
    <Card v-else><CardContent class="py-12 text-center text-muted-foreground">Проекты не найдены. Попробуйте изменить фильтры.</CardContent></Card>
    <div v-if="!error && !isLoading" class="flex flex-wrap items-center justify-between gap-3 text-sm">
      <span v-if="directOwned" class="text-muted-foreground">Всего: {{ ownedQuery.data.value?.page.totalElements ?? 0 }}</span>
      <div class="flex items-center gap-3"><Button variant="outline" size="sm" :disabled="page === 0 || fetching" @click="previousPage">Назад</Button><span>{{ page + 1 }}<template v-if="directOwned && totalPages"> / {{ totalPages }}</template></span><Button variant="outline" size="sm" :disabled="!hasNext || fetching" @click="nextPage">Далее</Button></div>
    </div>
    <p v-if="capped" class="text-sm text-muted-foreground">Достигнут лимит поиска. Уточните запрос или фильтры.</p>
  </section>
</template>
