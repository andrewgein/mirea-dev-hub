<script setup lang="ts">
import { computed, onScopeDispose, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { Plus, Search } from 'lucide-vue-next'
import { projectApi } from '@/entities/project/api'
import { projectTypes, projectStatuses, typeLabels, statusLabels, visibilityLabels, type ProjectType, type ProjectStatus, type ProjectVisibility } from '@/entities/project/types'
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
const reviewQueue = computed(() => Boolean(route.meta.reviewQueue))
const { data: session, isPending: sessionPending, error: sessionError, refetch: refetchSession,
  canCreateProject, canSeeProjectRegistry: canSeeAllProjects } = useRoles()
const personalView = computed(() => !globalSearch.value && !reviewQueue.value && (mine.value || Boolean(session.value && !canSeeAllProjects.value)))
const search = ref('')
const query = ref('')
const typeFilter = ref<ProjectType | ''>('')
const statusFilter = ref<ProjectStatus | ''>('')
const implementationFilter = ref<ImplementationStatus | ''>(reviewQueue.value ? 'UNDER_REVIEW' : '')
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

// Personal workspace always uses the existing participating API.
// The registry and global search continue to use OpenSearch.
watch([mine, globalSearch, reviewQueue], () => reset(), { flush: 'sync' })
watch([personalView, query, typeFilter, statusFilter, implementationFilter, sort, () => session.value?.id], () => {
  page.value = 0
  offsets.value = [0]
}, { flush: 'sync' })
const offset = computed(() => offsets.value[page.value] ?? 0)
const params = computed<SearchParams>(() => ({
  q: query.value || undefined,
  type: typeFilter.value || undefined,
  status: statusFilter.value || undefined,
  implementationStatus: implementationFilter.value || undefined,
  sort: sort.value,
  offset: offset.value,
  limit: size,
}))
const searchQuery = useQuery({
  queryKey: computed(() => ['projects', 'search', session.value?.id, params.value]),
  queryFn: () => searchApi.searchProjects(params.value),
  enabled: computed(() => !personalView.value && !sessionPending.value && !sessionError.value && Boolean(session.value?.id) && search.value.trim().slice(0, 255) === query.value),
  staleTime: 0,
  refetchInterval: computed(() => reviewQueue.value ? 15000 : false),
})
const personalQuery = useQuery({
  queryKey: computed(() => ['projects', '/projects/participating', { userId: session.value?.id, scope: 'PERSONAL', page: page.value, size }]),
  queryFn: () => projectApi.getParticipating('PERSONAL', { page: page.value, size }),
  enabled: computed(() => personalView.value && !sessionPending.value && !sessionError.value && Boolean(session.value?.id)),
  refetchInterval: 15000,
})
const projects = computed(() => personalView.value ? personalQuery.data.value?.content ?? [] : searchQuery.data.value?.projects ?? [])
const waitingForInput = computed(() => search.value.trim().slice(0, 255) !== query.value)
const isLoading = computed(() => sessionPending.value || (personalView.value ? personalQuery.isPending.value : waitingForInput.value || searchQuery.isPending.value))
const error = computed(() => sessionError.value ?? (personalView.value ? personalQuery.error.value : searchQuery.error.value))
const fetching = computed(() => personalView.value ? personalQuery.isFetching.value : searchQuery.isFetching.value)
const totalPages = computed(() => personalQuery.data.value?.page.totalPages ?? 0)
const nextOffset = computed(() => searchQuery.data.value?.nextOffset ?? null)
const capped = computed(() => !personalView.value && Boolean(searchQuery.data.value?.hasNext) && nextOffset.value !== null && nextOffset.value > 999)
const hasNext = computed(() => personalView.value ? page.value + 1 < totalPages.value : Boolean(searchQuery.data.value?.hasNext) && nextOffset.value !== null && nextOffset.value <= 999 && nextOffset.value > offset.value)
watch(() => personalQuery.data.value, result => {
  if (personalView.value && result && page.value >= result.page.totalPages && page.value > 0) page.value = Math.max(0, result.page.totalPages - 1)
})
function nextPage() {
  if (!hasNext.value || fetching.value || isLoading.value) return
  if (!personalView.value) {
    if (nextOffset.value === null) return
    offsets.value = [...offsets.value.slice(0, page.value + 1), nextOffset.value]
  }
  page.value++
}
function previousPage() { if (page.value > 0 && !fetching.value) page.value-- }
function reset() {
  clearTimeout(timer)
  search.value = ''; query.value = ''; typeFilter.value = ''; statusFilter.value = '';
  implementationFilter.value = reviewQueue.value ? 'UNDER_REVIEW' : ''; sort.value = 'RELEVANCE'
  page.value = 0; offsets.value = [0]
}
function retry() {
  if (sessionError.value || !session.value?.id) void refetchSession()
  else if (personalView.value) void personalQuery.refetch()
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
      <div class="space-y-2"><h1 class="text-2xl font-semibold tracking-tight">{{ reviewQueue ? 'Экспертиза проектов' : globalSearch ? 'Поиск проектов' : personalView ? 'Мои проекты' : 'Реестр проектов' }}</h1></div>
      <Button v-if="!globalSearch && !reviewQueue && canCreateProject" as-child class="gap-2"><RouterLink to="/projects/new"><Plus class="size-4" /> Новый проект</RouterLink></Button>
    </div>
    <Card v-if="!personalView"><CardContent class="space-y-4 pt-5">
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
          <RouterLink :to="reviewQueue ? `/projects/${project.id}/implementation` : `/projects/${project.id}`" class="min-w-0 break-words font-semibold text-primary hover:underline">
            {{ project.name }}
          </RouterLink>
          <Badge variant="secondary" class="shrink-0">{{ statusLabels[project.status] }}</Badge>
        </div>
        <p v-if="project.description" class="mt-1 whitespace-pre-line break-words text-sm text-muted-foreground">{{ project.description }}</p>
        <div class="mt-2 flex flex-wrap items-center gap-x-2 gap-y-1 text-xs text-muted-foreground">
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
    <p v-else class="py-8 text-sm text-muted-foreground">{{ personalView ? 'У вас пока нет проектов.' : reviewQueue && implementationFilter === 'UNDER_REVIEW' ? 'Нет проектов на рассмотрении по выбранным фильтрам.' : 'Проекты не найдены.' }}</p>
    <div v-if="!error && !isLoading && (page > 0 || hasNext)" class="flex flex-wrap items-center justify-end gap-3 text-sm">
      <div class="flex items-center gap-3"><Button variant="outline" size="sm" :disabled="page === 0 || fetching" @click="previousPage">Назад</Button><span>{{ page + 1 }}<template v-if="personalView && totalPages"> / {{ totalPages }}</template></span><Button variant="outline" size="sm" :disabled="!hasNext || fetching" @click="nextPage">Далее</Button></div>
    </div>
    <p v-if="capped" class="text-sm text-muted-foreground">Достигнут лимит поиска. Уточните запрос или фильтры.</p>
  </section>
</template>
