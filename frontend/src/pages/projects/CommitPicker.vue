<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useInfiniteQuery, useQuery } from '@tanstack/vue-query'
import { ChevronDown, Check, GitCommitHorizontal } from 'lucide-vue-next'
import { repositoryApi } from '@/entities/repository/api'
import type { Commit } from '@/entities/repository/types'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'

const props = defineProps<{ repositoryId: string; disabled: boolean }>()
const model = defineModel<{ branch: string; commitSha: string } | null>({ required: true })
const branch = ref(model.value?.branch ?? '')
const chosen = ref<Commit | null>(null)
const open = ref(false)
const search = ref('')
const info = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'browser']),
  queryFn: () => repositoryApi.getBrowser(props.repositoryId),
  retry: false,
})
const branches = useInfiniteQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'commit-picker-branches']),
  queryFn: ({ pageParam }) => repositoryApi.getBranches(props.repositoryId, pageParam),
  initialPageParam: 1,
  getNextPageParam: (last, pages) => last.length === 20 ? pages.length + 1 : undefined,
  retry: false,
})
const branchOptions = computed(() => [...new Set([info.data.value?.defaultBranch, branch.value,
  ...(branches.data.value?.pages.flat().map(item => item.name) ?? [])].filter((name): name is string => !!name))])
watch(() => info.data.value?.defaultBranch, value => {
  if (!branch.value && value) branch.value = value
}, { immediate: true })
watch(branch, () => { chosen.value = null; model.value = null; open.value = false; search.value = '' }, { flush: 'sync' })
const commits = useInfiniteQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'commit-picker', branch.value]),
  queryFn: ({ pageParam }) => repositoryApi.getCommits(props.repositoryId, pageParam, branch.value),
  enabled: computed(() => !!branch.value && !info.data.value?.empty),
  initialPageParam: 1,
  getNextPageParam: (last, pages) => last.length === 20 ? pages.length + 1 : undefined,
  retry: false,
})
const items = computed(() => {
  const unique = new Map<string, Commit>()
  for (const item of commits.data.value?.pages.flat() ?? []) {
    if (/^(?:[0-9a-f]{40}|[0-9a-f]{64})$/.test(item.sha)) unique.set(item.sha, item)
  }
  return [...unique.values()]
})
const visible = computed(() => {
  const q = search.value.trim().toLowerCase()
  return items.value.filter(item => `${item.message} ${item.sha} ${item.author}`.toLowerCase().includes(q))
})
function choose(item: Commit) {
  if (props.disabled || !branch.value) return
  chosen.value = item
  model.value = { branch: branch.value, commitSha: item.sha }
  open.value = false
  search.value = ''
}
watch(items, values => {
  if (model.value && model.value.branch === branch.value) {
    chosen.value = values.find(item => item.sha === model.value?.commitSha) ?? chosen.value
  } else if (!chosen.value && values[0] && !props.disabled) {
    choose(values[0])
  }
}, { immediate: true })
function title(item: Commit) { return item.message.split('\n')[0]?.trim() || 'Без сообщения' }
function date(value: string) {
  const parsed = new Date(value)
  return Number.isNaN(parsed.getTime()) ? '' : parsed.toLocaleString('ru-RU')
}
</script>

<template>
  <div class="space-y-2" @keydown.esc.stop="open = false">
    <Label for="submission-branch">Ветка</Label>
    <select id="submission-branch" v-model="branch" :disabled="disabled || !branchOptions.length" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm">
      <option value="" disabled>Выберите ветку</option>
      <option v-for="name in branchOptions" :key="name" :value="name">{{ name }}</option>
    </select>
    <Button v-if="branches.hasNextPage.value" type="button" variant="ghost" size="sm" :disabled="disabled || branches.isFetchingNextPage.value" @click="branches.fetchNextPage()">Загрузить ещё ветки</Button>
    <p v-if="info.isError.value" class="text-xs text-destructive">Не удалось загрузить репозиторий. <button type="button" class="underline" @click="info.refetch()">Повторить</button></p>
    <p v-if="branches.isError.value" class="text-xs text-destructive">Не удалось загрузить ветки. <button type="button" class="underline" @click="branches.refetch()">Повторить</button></p>
    <Label for="submission-commit">Коммит</Label>
    <button id="submission-commit" type="button" :aria-expanded="open" aria-controls="submission-commit-list" :disabled="disabled || !branch" class="flex w-full items-center gap-2 rounded-md border border-input bg-background px-3 py-2 text-left text-sm disabled:opacity-50" @click="open = !open; search = ''">
      <GitCommitHorizontal class="size-4 shrink-0 text-muted-foreground" />
      <span class="min-w-0 flex-1">
        <span class="block truncate">{{ chosen ? title(chosen) : model ? 'Ранее выбранный коммит' : 'Выберите коммит' }}</span>
        <span v-if="model" class="block text-xs text-muted-foreground">{{ model.commitSha.slice(0, 7) }}</span>
      </span>
      <ChevronDown class="size-4 shrink-0 text-muted-foreground" />
    </button>
    <div v-if="open" id="submission-commit-list" class="space-y-2 rounded-md border bg-background p-2 shadow-sm">
      <Input v-model="search" aria-label="Поиск по загруженным коммитам" placeholder="Поиск по сообщению или SHA" />
      <div class="max-h-64 overflow-y-auto">
        <button v-for="item in visible" :key="item.sha" type="button" :disabled="disabled" :aria-pressed="model?.commitSha === item.sha" class="flex w-full items-center gap-2 rounded px-2 py-2 text-left text-sm hover:bg-muted" :class="{ 'bg-muted': model?.commitSha === item.sha }" @click="choose(item)">
          <span class="min-w-0 flex-1"><span class="block truncate">{{ title(item) }}</span><span class="block text-xs text-muted-foreground">{{ item.sha.slice(0, 7) }} · {{ date(item.createdAt) }}</span></span>
          <Check v-if="model?.commitSha === item.sha" class="size-4 shrink-0 text-primary" />
        </button>
        <p v-if="!visible.length && !commits.isFetching.value && !commits.isError.value" class="p-2 text-xs text-muted-foreground">Коммиты не найдены.</p>
      </div>
      <p v-if="commits.isFetching.value" class="px-2 text-xs text-muted-foreground">Загрузка коммитов…</p>
      <Button v-if="commits.hasNextPage.value" type="button" variant="ghost" size="sm" :disabled="disabled || commits.isFetching.value" @click="commits.fetchNextPage()">Загрузить более старые</Button>
      <p v-if="search && commits.hasNextPage.value" class="px-2 text-xs text-muted-foreground">Поиск по загруженным коммитам. Можно загрузить более старые.</p>
    </div>
    <p v-if="commits.isError.value" class="text-xs text-destructive">Не удалось загрузить коммиты. <button type="button" class="underline" @click="commits.refetch()">Повторить</button></p>
    <p v-else-if="info.data.value?.empty" class="text-xs text-muted-foreground">В репозитории пока нет коммитов.</p>
    <p v-else-if="branch && commits.isPending.value" class="text-xs text-muted-foreground">Загрузка коммитов…</p>
  </div>
</template>
