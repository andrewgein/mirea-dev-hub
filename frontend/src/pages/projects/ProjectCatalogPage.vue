<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { Plus, Search } from 'lucide-vue-next'
import { projectApi } from '@/entities/project/api'
import { projectTypes, projectStatuses, typeLabels, statusLabels, visibilityLabels, type ProjectType, type ProjectStatus, type ProjectVisibility, type PersonalProjectScope } from '@/entities/project/types'
import { implementationStatusLabels, type ImplementationStatus } from '@/entities/implementation/types'
import { useRoles } from '@/entities/session/roles'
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
const { data: session, isPending: sessionPending, error: sessionError, refetch: refetchSession,
  canCreateProject, canSeeProjectRegistry: canSeeAllProjects } = useRoles()
const personalView = computed(() => !globalSearch.value && (mine.value || Boolean(session.value && !canSeeAllProjects.value)))
const personalTabs = [
  { id: 'PERSONAL', label: 'Все' },
  { id: 'OWNED', label: 'Собственные' },
  { id: 'MEMBER', label: 'Участвую' },
] as const
const personalScope = computed<PersonalProjectScope>(() =>
  route.query.scope === 'OWNED' || route.query.scope === 'MEMBER' ? route.query.scope : 'PERSONAL',
)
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

// Personal lists without filters come from PostgreSQL, even before indexing.
const directPersonal = computed(() => personalView.value && !search.value.trim() && !query.value && !typeFilter.value && !statusFilter.value && !implementationFilter.value && sort.value === 'RELEVANCE')
watch([mine, globalSearch, personalView, personalScope, query, typeFilter, statusFilter, implementationFilter, sort, directPersonal, () => session.value?.id], () => {
  page.value = 0
  offsets.value = [0]
}, { flush: 'sync' })
const offset = computed(() => offsets.value[page.value] ?? 0)
const params = computed<SearchParams>(() => ({
  q: query.value || undefined,
  type: typeFilter.value || undefined,
  status: statusFilter.value || undefined,
  implementationStatus: implementationFilter.value || undefined,
  scope: personalView.value ? personalScope.value : undefined,
  ownerId: personalView.value && personalScope.value === 'OWNED' ? session.value?.id : undefined,
  sort: sort.value,
  offset: offset.value,
  limit: size,
}))
const searchQuery = useQuery({
  queryKey: computed(() => ['projects', 'search', session.value?.id, params.value]),
  queryFn: () => searchApi.searchProjects(params.value),
  enabled: computed(() => !directPersonal.value && !sessionPending.value && (!personalView.value || Boolean(session.value?.id)) && search.value.trim().slice(0, 255) === query.value),
  staleTime: 0,
  refetchInterval: computed(() => personalView.value ? 15000 : false),
})
const personalQuery = useQuery({
  queryKey: computed(() => ['projects', '/projects/participating', { userId: session.value?.id, scope: personalScope.value, page: page.value, size }]),
  queryFn: () => projectApi.getParticipating(personalScope.value, { page: page.value, size }),
  enabled: computed(() => directPersonal.value && Boolean(session.value?.id)),
  refetchInterval: 15000,
})
const projects = computed(() => directPersonal.value ? personalQuery.data.value?.content ?? [] : searchQuery.data.value?.projects ?? [])
const waitingForInput = computed(() => search.value.trim().slice(0, 255) !== query.value)
const isLoading = computed(() => directPersonal.value ? sessionPending.value || personalQuery.isPending.value : waitingForInput.value || sessionPending.value || searchQuery.isPending.value)
const error = computed(() => directPersonal.value ? personalQuery.error.value : (mine.value ? sessionError.value : null) ?? searchQuery.error.value)
const fetching = computed(() => directPersonal.value ? personalQuery.isFetching.value : searchQuery.isFetching.value)
const totalPages = computed(() => personalQuery.data.value?.page.totalPages ?? 0)
const nextOffset = computed(() => searchQuery.data.value?.nextOffset ?? null)
const capped = computed(() => !directPersonal.value && Boolean(searchQuery.data.value?.hasNext) && nextOffset.value !== null && nextOffset.value > 999)
const hasNext = computed(() => directPersonal.value ? page.value + 1 < totalPages.value : Boolean(searchQuery.data.value?.hasNext) && nextOffset.value !== null && nextOffset.value <= 999 && nextOffset.value > offset.value)
watch(() => personalQuery.data.value, result => {
  if (directPersonal.value && result && page.value >= result.page.totalPages && page.value > 0) page.value = Math.max(0, result.page.totalPages - 1)
})
function nextPage() {
  if (!hasNext.value || fetching.value || isLoading.value) return
  if (!directPersonal.value) {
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
  if (directPersonal.value) void personalQuery.refetch()
  else if (mine.value && !session.value?.id) void refetchSession()
  else void searchQuery.refetch()
}
function visibilityLabel(value: string) { return visibilityLabels[value as ProjectVisibility] ?? value }
function implementationLabel(project: (typeof projects.value)[number]) {
  return 'implementationStatus' in project ? implementationStatusLabels[project.implementationStatus] : null
}
</script>

<template>
  <section class="space-y-5">
    <div class="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
      <div class="space-y-2"><h1 class="text-2xl font-semibold tracking-tight">{{ globalSearch ? 'Поиск проектов' : personalView ? 'Мои проекты' : 'Реестр проектов' }}</h1></div>
      <Button v-if="!globalSearch && canCreateProject" as-child class="gap-2"><RouterLink to="/projects/new"><Plus class="size-4" /> Новый проект</RouterLink></Button>
    </div>
    <nav v-if="personalView" aria-label="Мои проекты" class="flex gap-5 overflow-x-auto border-b border-border">
      <RouterLink v-for="item in personalTabs" :key="item.id"
        :to="{ path: route.path, query: { ...route.query, scope: item.id === 'PERSONAL' ? undefined : item.id } }"
        :aria-current="personalScope === item.id ? 'page' : undefined"
        class="shrink-0 border-b-2 px-1 pb-2 text-sm font-medium transition-colors hover:text-foreground"
        :class="personalScope === item.id ? 'border-primary text-foreground' : 'border-transparent text-muted-foreground'">
        {{ item.label }}
      </RouterLink>
    </nav>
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
    <div v-else-if="isLoading" class="divide-y divide-border border-y border-border" aria-busy="true">
      <div v-for="i in 3" :key="i" class="space-y-2 py-4">
        <Skeleton class="h-5 w-48 max-w-full" />
        <Skeleton class="h-4 w-80 max-w-full" />
      </div>
    </div>
    <ul v-else-if="projects.length" aria-label="Проекты" class="divide-y divide-border border-y border-border">
      <li v-for="project in projects" :key="project.id" class="min-w-0 py-4">
        <div class="flex flex-wrap items-start justify-between gap-x-4 gap-y-2">
          <RouterLink :to="`/projects/${project.id}`" class="min-w-0 break-words font-semibold text-primary hover:underline">
            {{ project.name }}
          </RouterLink>
          <Badge variant="secondary" class="shrink-0">{{ statusLabels[project.status] }}</Badge>
        </div>
        <p v-if="project.description" class="mt-1 whitespace-pre-line break-words text-sm text-muted-foreground">{{ project.description }}</p>
        <div class="mt-2 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-muted-foreground">
          <template v-if="personalView && personalScope === 'PERSONAL'">
            <span>{{ project.ownerId === session?.id ? 'Владелец' : 'Участник' }}</span>
            <span aria-hidden="true">·</span>
          </template>
          <span>{{ typeLabels[project.type] }}</span>
          <span aria-hidden="true">·</span>
          <span>{{ visibilityLabel(project.visibility) }}</span>
          <template v-if="implementationLabel(project)">
            <span aria-hidden="true">·</span>
            <span>Внедрение: {{ implementationLabel(project) }}</span>
          </template>
        </div>
      </li>
    </ul>
    <p v-else class="py-8 text-sm text-muted-foreground">{{ directPersonal && personalScope === 'MEMBER' ? 'Вы пока не участвуете в чужих проектах.' : directPersonal && personalScope === 'OWNED' ? 'У вас пока нет собственных проектов.' : 'Проекты не найдены.' }}</p>
    <div v-if="!error && !isLoading && (page > 0 || hasNext)" class="flex flex-wrap items-center justify-end gap-3 text-sm">
      <div class="flex items-center gap-3"><Button variant="outline" size="sm" :disabled="page === 0 || fetching" @click="previousPage">Назад</Button><span>{{ page + 1 }}<template v-if="directPersonal && totalPages"> / {{ totalPages }}</template></span><Button variant="outline" size="sm" :disabled="!hasNext || fetching" @click="nextPage">Далее</Button></div>
    </div>
    <p v-if="capped" class="text-sm text-muted-foreground">Достигнут лимит поиска. Уточните запрос или фильтры.</p>
  </section>
</template>
