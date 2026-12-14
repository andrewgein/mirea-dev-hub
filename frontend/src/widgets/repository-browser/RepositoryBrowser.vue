<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useInfiniteQuery, useQuery } from '@tanstack/vue-query'
import { GitBranch, Folder, PanelLeft } from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { repositoryApi } from '@/entities/repository/api'
import type { RepositoryEntry } from '@/entities/repository/types'
import RepositoryDirectory from './RepositoryDirectory.vue'
import RepositoryTreeNode from './RepositoryTreeNode.vue'
import RepositoryFileViewer from './RepositoryFileViewer.vue'
import RepositoryReadme from './RepositoryReadme.vue'

const props = defineProps<{ repositoryId: string; repositoryName: string; overview?: boolean }>()
const route = useRoute()
const router = useRouter()
const queryValue = (key: string) => !props.overview && typeof route.query[key] === 'string' ? route.query[key] as string : ''
const browser = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'browser']),
  queryFn: () => repositoryApi.getBrowser(props.repositoryId), retry: false, staleTime: 15_000,
})
const { data: info, error: infoError, isPending: infoPending } = browser
const gitRef = computed(() => queryValue('ref') || info.value?.defaultBranch || '')
const currentPath = computed(() => queryValue('path'))
const isFile = computed(() => !!currentPath.value && queryValue('file') === '1')
const canBrowse = computed(() => !!info.value && !info.value.empty && !!gitRef.value)
const treeVisible = ref(true)
const branches = useInfiniteQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'browser-branches']),
  queryFn: ({ pageParam }) => repositoryApi.getBranches(props.repositoryId, pageParam),
  initialPageParam: 1,
  getNextPageParam: (lastPage, _pages, lastPageParam) => lastPage.length >= 20 ? lastPageParam + 1 : undefined,
  enabled: computed(() => !!info.value && !info.value.empty), retry: false, staleTime: 15_000,
})
const { data: branchPages, error: branchError, hasNextPage, isFetchingNextPage, fetchNextPage } = branches
const branchItems = computed(() => branchPages.value?.pages.flat() ?? [])
const branchOptions = computed(() => [...new Set([info.value?.defaultBranch, gitRef.value, ...branchItems.value.map(branch => branch.name)].filter((name): name is string => !!name))])
watch(() => props.repositoryId, () => { treeVisible.value = true })
const root = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'tree', gitRef.value, '']),
  queryFn: ({ signal }) => repositoryApi.getTree(props.repositoryId, gitRef.value, '', signal),
  enabled: canBrowse, retry: false, staleTime: 15_000,
})
const directory = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'tree', gitRef.value, currentPath.value]),
  queryFn: ({ signal }) => repositoryApi.getTree(props.repositoryId, gitRef.value, currentPath.value, signal),
  enabled: computed(() => canBrowse.value && !!currentPath.value && !isFile.value), retry: false, staleTime: 15_000,
})
const file = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'file', gitRef.value, currentPath.value]),
  queryFn: ({ signal }) => repositoryApi.getFile(props.repositoryId, gitRef.value, currentPath.value, signal),
  enabled: computed(() => canBrowse.value && isFile.value), retry: false, staleTime: 15_000,
})
const { data: rootEntries, error: rootError, isPending: rootPending } = root
const { data: currentFile, error: fileError, isPending: filePending } = file
const currentDirectory = computed(() => currentPath.value ? directory.data.value : rootEntries.value)
const directoryError = computed(() => currentPath.value ? directory.error.value : rootError.value)
const directoryPending = computed(() => currentPath.value ? directory.isPending.value : rootPending.value)
const readmeEntry = computed(() => rootEntries.value?.find(entry => entry.type === 'file' && /^readme\.(md|markdown)$/i.test(entry.name)))
const readme = useQuery({
  queryKey: computed(() => ['repository', props.repositoryId, 'file', gitRef.value, readmeEntry.value?.path ?? '']),
  queryFn: ({ signal }) => repositoryApi.getFile(props.repositoryId, gitRef.value, readmeEntry.value!.path, signal),
  enabled: computed(() => canBrowse.value && !currentPath.value && !!readmeEntry.value), retry: false, staleTime: 15_000,
})
const { data: readmeFile, error: readmeError, isPending: readmePending } = readme
const crumbs = computed(() => currentPath.value.split('/').filter(Boolean).map((name, index, parts) => ({ name, path: parts.slice(0, index + 1).join('/') })))
function navigate(path: string, file = false, branch = gitRef.value) {
  const query = {
    ...(props.overview ? {} : route.query),
    repository: props.repositoryId,
    ref: branch || undefined,
    path: path || undefined,
    file: file ? '1' : undefined,
  }
  if (props.overview) {
    void router.push({ path: `/projects/${encodeURIComponent(String(route.params.id))}/repositories`, query })
  } else {
    void router.push({ query })
  }
}
function open(entry: RepositoryEntry) { navigate(entry.path, entry.type !== 'dir') }
function changeBranch(event: Event) { navigate('', false, (event.target as HTMLSelectElement).value) }
</script>

<template>
  <div class="min-w-0 space-y-4">
    <p v-if="infoPending" class="text-sm text-muted-foreground">Загрузка репозитория…</p>
    <Alert v-else-if="infoError" variant="destructive"><AlertDescription>{{ infoError.message }} <Button size="sm" variant="ghost" @click="browser.refetch()">Повторить</Button></AlertDescription></Alert>
    <template v-else-if="info">
      <div v-if="!info.empty" class="flex min-w-0 flex-wrap items-center gap-2">
        <template>
          <label class="flex min-w-0 items-center gap-2 rounded-md border px-2 py-1.5 text-sm">
            <GitBranch class="size-4 shrink-0" />
            <select class="max-w-48 bg-background outline-none" :value="gitRef" aria-label="Ветка репозитория" @change="changeBranch">
              <option v-if="!gitRef" value="" disabled>Выберите ветку</option>
              <option v-for="branch in branchOptions" :key="branch" :value="branch">{{ branch }}</option>
            </select>
          </label>
          <button v-if="hasNextPage" type="button" class="text-xs text-muted-foreground hover:text-foreground disabled:opacity-50" :disabled="isFetchingNextPage" @click="fetchNextPage()">{{ isFetchingNextPage ? 'Загрузка…' : 'Ещё ветки' }}</button>
          <span v-if="branchError" class="text-xs text-destructive">Не удалось загрузить список веток</span>
        </template>
      </div>
      <p v-if="info.empty" class="rounded-md border p-4 text-sm text-muted-foreground">Репозиторий пуст. Сделайте первый commit и push, затем обновите страницу.</p>
      <p v-else-if="!gitRef" class="text-sm text-muted-foreground">Выберите ветку для просмотра файлов.</p>
      <template v-else>
        <nav class="flex min-w-0 flex-wrap items-center gap-1 text-sm" aria-label="Путь в репозитории">
          <Button v-if="currentPath" variant="ghost" size="sm" :aria-label="treeVisible ? 'Скрыть дерево файлов' : 'Показать дерево файлов'" @click="treeVisible = !treeVisible"><PanelLeft class="size-4" /></Button>
          <button type="button" class="flex items-center gap-1 break-all font-medium text-primary hover:underline" @click="navigate('')"><Folder class="size-4 shrink-0" />{{ repositoryName }}</button>
          <template v-for="(crumb, index) in crumbs" :key="crumb.path">
            <span class="text-muted-foreground">/</span>
            <span v-if="index === crumbs.length - 1" class="break-all font-medium">{{ crumb.name }}</span>
            <button v-else type="button" class="break-all text-primary hover:underline" @click="navigate(crumb.path)">{{ crumb.name }}</button>
          </template>
        </nav>
        <div class="grid min-w-0 items-start gap-4" :class="currentPath && treeVisible ? 'lg:grid-cols-[minmax(210px,1fr)_minmax(0,3fr)]' : 'grid-cols-1'">
          <aside v-if="currentPath && treeVisible" class="max-h-80 min-w-0 overflow-auto rounded-md border p-2 lg:max-h-[70vh]">
            <p class="px-2 py-1.5 text-xs font-semibold text-muted-foreground">Файлы</p>
            <p v-if="rootPending" class="p-2 text-xs text-muted-foreground">Загрузка…</p>
            <button v-else-if="rootError" type="button" class="p-2 text-xs text-destructive" @click="root.refetch()">Повторить загрузку дерева</button>
            <RepositoryTreeNode v-for="entry in rootEntries ?? []" v-else :key="`${gitRef}:${entry.path}`" :repository-id="repositoryId" :git-ref="gitRef" :entry="entry" :active-path="currentPath" @open="open" />
          </aside>
          <div class="min-w-0 space-y-4">
            <template v-if="isFile">
              <p v-if="filePending" class="text-sm text-muted-foreground">Загрузка файла…</p>
              <Alert v-else-if="fileError" variant="destructive"><AlertDescription>{{ fileError.message }}</AlertDescription></Alert>
              <RepositoryFileViewer v-else-if="currentFile" :key="`${gitRef}:${currentPath}`" :file="currentFile" />
            </template>
            <template v-else>
              <p v-if="directoryPending" class="text-sm text-muted-foreground">Загрузка файлов…</p>
              <Alert v-else-if="directoryError" variant="destructive"><AlertDescription>{{ directoryError.message }}</AlertDescription></Alert>
              <RepositoryDirectory v-else :entries="currentDirectory ?? []" @open="open" />
              <template v-if="!currentPath && readmeEntry && !directoryError">
                <p v-if="readmePending" class="text-sm text-muted-foreground">Загрузка README…</p>
                <p v-else-if="readmeError || readmeFile?.content === null" class="text-sm text-muted-foreground">README недоступен для предпросмотра.</p>
                <RepositoryReadme v-else-if="readmeFile?.content != null" :name="readmeEntry.name" :content="readmeFile.content" />
              </template>
            </template>
          </div>
        </div>
      </template>
    </template>
  </div>
</template>
