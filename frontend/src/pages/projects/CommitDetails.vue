<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { useQuery } from '@tanstack/vue-query'
import { ArrowLeft, Code, FileCode, GitCommitHorizontal } from 'lucide-vue-next'
import { repositoryApi } from '@/entities/repository/api'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'

const props = defineProps<{ projectId: string; repositoryId: string; sha: string }>()
const validSha = computed(() => /^(?:[0-9a-f]{40}|[0-9a-f]{64})$/.test(props.sha))
const commitQuery = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'commit-detail', props.sha]),
  queryFn: () => repositoryApi.getCommit(props.repositoryId, props.sha),
  enabled: validSha, retry: false, staleTime: 60_000,
})
const { data: commit, isPending: commitLoading, error: commitError } = commitQuery
const diffQuery = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'commit-diff', props.sha]),
  queryFn: () => repositoryApi.getCommitDiff(props.repositoryId, props.sha),
  enabled: computed(() => validSha.value && !!commit.value && !commitError.value),
  retry: false, staleTime: 60_000,
})
const { data: diff, isPending: diffLoading, error: diffError } = diffQuery
const backTarget = computed(() => ({ path: `/projects/${props.projectId}`, query: { repository: props.repositoryId, tab: 'commits' } }))
const codeTarget = computed(() => ({ path: `/projects/${props.projectId}`, query: { repository: props.repositoryId, ref: props.sha } }))
const allLines = computed(() => (diff.value?.content || '').split('\n'))
const lines = computed(() => allLines.value.slice(0, 5000))
const limited = computed(() => !!diff.value?.truncated || allLines.value.length > 5000)
function date(value: string) {
  const parsed = new Date(value)
  return value && !Number.isNaN(parsed.getTime()) ? parsed.toLocaleString('ru-RU') : ''
}
function lineClass(line: string) {
  if (line.startsWith('diff --git') || line.startsWith('index ') || line.startsWith('+++ ') || line.startsWith('--- ')) return 'bg-muted text-muted-foreground'
  if (line.startsWith('@@')) return 'bg-blue-50 text-blue-700 dark:bg-blue-950/50 dark:text-blue-300'
  if (line.startsWith('+')) return 'bg-emerald-50 text-emerald-900 dark:bg-emerald-950/50 dark:text-emerald-200'
  if (line.startsWith('-')) return 'bg-red-50 text-red-900 dark:bg-red-950/50 dark:text-red-200'
  return ''
}
</script>

<template>
  <div class="min-w-0 space-y-4">
    <div class="flex flex-wrap items-center justify-between gap-2">
      <Button as-child variant="ghost" size="sm"><RouterLink :to="backTarget"><ArrowLeft class="size-4" /> К коммитам</RouterLink></Button>
      <Button v-if="commit && !commitError" as-child variant="outline" size="sm"><RouterLink :to="codeTarget"><Code class="size-4" /> Просмотреть код</RouterLink></Button>
    </div>
    <Alert v-if="!validSha" variant="destructive"><AlertDescription>Некорректный SHA коммита.</AlertDescription></Alert>
    <p v-else-if="commitLoading" class="text-sm text-muted-foreground">Загрузка коммита…</p>
    <Alert v-else-if="commitError" variant="destructive"><AlertDescription>{{ commitError.message }} <Button type="button" variant="ghost" size="sm" @click="commitQuery.refetch()">Повторить</Button></AlertDescription></Alert>
    <template v-else-if="commit">
      <div class="space-y-2 border-b pb-4">
        <h2 class="whitespace-pre-wrap break-words text-lg font-semibold">{{ commit.message || 'Без сообщения' }}</h2>
        <p class="text-sm text-muted-foreground">{{ commit.author }} · {{ date(commit.createdAt) }}</p>
        <div class="flex items-center gap-2 text-sm text-muted-foreground"><GitCommitHorizontal class="size-4 shrink-0" /><code class="break-all">{{ commit.sha }}</code></div>
        <div v-if="commit.parents.length" class="flex flex-wrap items-center gap-2 text-xs text-muted-foreground">
          Родительские коммиты:
          <RouterLink v-for="parent in commit.parents" :key="parent" :to="{ path: `/projects/${projectId}`, query: { repository: repositoryId, tab: 'commits', commit: parent } }" class="text-primary hover:underline">{{ parent.slice(0, 8) }}</RouterLink>
        </div>
      </div>
      <div v-if="commit.files.length" class="space-y-2">
        <h3 class="font-medium">Изменённые файлы ({{ commit.files.length }})</h3>
        <div class="max-h-64 divide-y overflow-auto rounded-md border">
          <div v-for="(file, index) in commit.files" :key="`${index}:${file}`" class="flex items-center gap-2 px-3 py-2 text-sm"><FileCode class="size-4 shrink-0 text-muted-foreground" /><span class="min-w-0 break-all">{{ file }}</span></div>
        </div>
      </div>
      <div class="min-w-0 space-y-2">
        <h3 class="font-medium">Изменения коммита</h3>
        <p v-if="commit.parents.length > 1" class="text-xs text-muted-foreground">Merge-коммит: отображаются изменения в формате diff, возвращённом Git-сервером.</p>
        <p v-if="diffLoading" class="text-sm text-muted-foreground">Загрузка изменений…</p>
        <Alert v-else-if="diffError" variant="destructive"><AlertDescription>{{ diffError.message }} <Button type="button" variant="ghost" size="sm" @click="diffQuery.refetch()">Повторить</Button></AlertDescription></Alert>
        <template v-else-if="diff">
          <p v-if="limited" class="text-sm text-muted-foreground">Diff слишком большой. Показана только его начальная часть.</p>
          <p v-if="!diff.content" class="text-sm text-muted-foreground">Git-сервер не вернул текстовых изменений для этого коммита.</p>
          <div v-else class="max-h-[70vh] max-w-full overflow-auto rounded-md border font-mono text-xs leading-5">
            <div class="w-max min-w-full">
              <div v-for="(line, index) in lines" :key="index" class="min-h-5 whitespace-pre px-3" :class="lineClass(line)">{{ line || ' ' }}</div>
            </div>
          </div>
        </template>
      </div>
    </template>
  </div>
</template>
