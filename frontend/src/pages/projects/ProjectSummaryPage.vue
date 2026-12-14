<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { usePermissions } from '@/entities/access/access'
import { repositoryApi } from '@/entities/repository/api'
import { repositoryStatusLabels } from '@/entities/repository/types'
import { Alert, AlertDescription } from '@/components/ui/alert'
import RepositoryBrowser from '@/widgets/repository-browser/RepositoryBrowser.vue'
import { useProject } from '@/entities/project/project'
import { statusLabels } from '@/entities/project/types'
import { Badge } from '@/components/ui/badge'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

const route = useRoute()
const projectId = computed(() => String(route.params.id))
const { data: project } = useProject(projectId)
const { hasPermission, isPending: permissionsLoading, error: permissionsError } = usePermissions(projectId)
const canRead = computed(() => hasPermission('READ_REPOSITORY'))
const repositories = useQuery({
  queryKey: computed(() => ['repositories', projectId.value]),
  queryFn: () => repositoryApi.getAll(projectId.value),
  enabled: canRead,
  refetchInterval: 5000,
  retry: false,
})
const { data: items, isPending: listLoading, error: listError } = repositories
// createDefault creates a repository only when the project has none.
// There is no persisted default flag, so select the oldest, not the first alphabetically.
const defaultRepository = computed(() => [...(items.value ?? [])].sort((a, b) =>
  Date.parse(a.createdAt) - Date.parse(b.createdAt) || a.id.localeCompare(b.id),
)[0])
const repositoryLink = computed(() => ({
  path: `/projects/${encodeURIComponent(projectId.value)}/repositories`,
  query: defaultRepository.value ? { repository: defaultRepository.value.id } : {},
}))
</script>

<template>
  <section class="min-w-0 space-y-4">
    <Card v-if="permissionsLoading">
      <CardContent class="py-4 text-sm text-muted-foreground">Проверяем права доступа…</CardContent>
    </Card>
    <Alert v-else-if="permissionsError" variant="destructive">
      <AlertDescription>{{ permissionsError.message }}</AlertDescription>
    </Alert>
    <Card v-else-if="canRead" class="min-w-0">
      <CardHeader>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <CardTitle as="h2" class="min-w-0 break-all text-base">{{ defaultRepository?.name || 'Репозиторий проекта' }}</CardTitle>
          <RouterLink :to="repositoryLink" class="shrink-0 text-sm text-primary hover:underline">Все репозитории</RouterLink>
        </div>
      </CardHeader>
      <CardContent class="min-w-0 space-y-4">
        <p v-if="listLoading" class="text-sm text-muted-foreground">Загрузка репозитория…</p>
        <Alert v-else-if="listError" variant="destructive">
          <AlertDescription>{{ listError.message }}</AlertDescription>
        </Alert>
        <p v-else-if="!defaultRepository" class="text-sm text-muted-foreground">Репозиторий проекта пока не создан.</p>
        <p v-else-if="defaultRepository.status !== 'READY'" class="text-sm text-muted-foreground">{{ repositoryStatusLabels[defaultRepository.status] }}. Статус обновляется автоматически.</p>
        <RepositoryBrowser v-else :key="defaultRepository.id" :repository-id="defaultRepository.id" :repository-name="defaultRepository.name" overview />
      </CardContent>
    </Card>
    <Card v-else><CardHeader><CardTitle as="h2" class="text-base">Обзор проекта</CardTitle></CardHeader><CardContent v-if="project" class="space-y-4"><div class="flex items-center justify-between gap-4 border-b pb-4"><div><p class="font-medium">Статус разработки</p><p class="mt-1 text-sm text-muted-foreground">Репозитории, требования и участники команды</p></div><Badge variant="secondary">{{ statusLabels[project.status] }}</Badge></div><p class="text-sm leading-6 text-muted-foreground">Используйте вкладки, чтобы перейти к репозиториям, требованиям и истории внедрения.</p></CardContent></Card>
  </section>
</template>
