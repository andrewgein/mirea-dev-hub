<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import RepositoryBrowser from '@/widgets/repository-browser/RepositoryBrowser.vue'
import CommitDetails from './CommitDetails.vue'
import { useInfiniteQuery, useQuery, useQueryClient } from '@tanstack/vue-query'
import { usePermissions } from '@/entities/access/access'
import { useProject } from '@/entities/project/project'
import { typeLabels, statusLabels, visibilityLabels } from '@/entities/project/types'
import ProfileDisplayName from '@/entities/profile/ProfileDisplayName.vue'
import { Lock } from 'lucide-vue-next'
import { repositoryApi } from '@/entities/repository/api'
import { repositoryStatusLabels, type CreatePullRequestRequest } from '@/entities/repository/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const route = useRoute()
const router = useRouter()
const projectId = computed(() => String(route.params.id ?? ''))
const { data: summaryProject, isPending: summaryPending, error: summaryError } = useProject(projectId)
const client = useQueryClient()
const { hasPermission, isPending: permissionsLoading, error: permissionsError } = usePermissions(projectId)
const canRead = computed(() => hasPermission('READ_REPOSITORY'))
const canManage = computed(() => hasPermission('MANAGE_REPOSITORIES'))
const canWrite = computed(() => hasPermission('WRITE_REPOSITORY'))
const list = useQuery({
  queryKey: computed(() => ['repositories', projectId.value]),
  queryFn: () => repositoryApi.getAll(projectId.value),
  enabled: canRead,
  refetchInterval: 5000,
  retry: false,
})
const { data: repositories, isPending: listLoading, error: listError } = list
const defaultRepository = computed(() => [...(repositories.value ?? [])].sort((a, b) =>
  Date.parse(a.createdAt) - Date.parse(b.createdAt) || a.id.localeCompare(b.id),
)[0])
const selectedId = computed(() => typeof route.query.repository === 'string'
  ? route.query.repository
  : (defaultRepository.value?.id ?? ''))
const selected = computed(() => repositories.value?.find(r => r.id === selectedId.value))
const detail = useQuery({
  queryKey: computed(() => ['repository', selectedId.value]),
  queryFn: () => repositoryApi.getById(selectedId.value),
  enabled: computed(() => canRead.value && Boolean(selected.value)),
  retry: false,
  refetchInterval: 5000,
})
const { data: repo, error: repoError } = detail
const current = computed(() => selected.value ? (repo.value?.id === selectedId.value ? repo.value : selected.value) : undefined)
const ready = computed(() => canRead.value && current.value?.status === 'READY')
const tabs = [
  { id: 'code', label: 'Код' },
  { id: 'branches', label: 'Ветки' }, { id: 'commits', label: 'Коммиты' },
  { id: 'pulls', label: 'Pull Requests' },
] as const
type Tab = typeof tabs[number]['id']
type DataTab = Exclude<Tab, 'code'>
const tab = computed<Tab>(() => tabs.find(item => item.id === route.query.tab)?.id ?? 'code')
const commitSha = computed(() => typeof route.query.commit === 'string' ? route.query.commit : '')
const page = ref(1)
const number = ref<number | null>(null)
const showDiff = ref(false)
const error = ref('')
const message = ref('')
const busy = ref(false)
const copied = ref(false)
const prForm = ref<CreatePullRequestRequest>({ title: '', body: '', head: '', base: '' })
// PR branch selectors
const prBranchesEnabled = computed(() => ready.value && canWrite.value && tab.value === 'pulls')
const prBrowser = useQuery({
  queryKey: computed(() => ['repository', selectedId.value, 'browser']),
  queryFn: () => repositoryApi.getBrowser(selectedId.value),
  enabled: prBranchesEnabled, retry: false, staleTime: 15_000,
})
const { data: prInfo, isPending: prInfoPending, error: prInfoError } = prBrowser
const prBranches = useInfiniteQuery({
  queryKey: computed(() => ['repository', selectedId.value, 'browser-branches']),
  queryFn: ({ pageParam }) => repositoryApi.getBranches(selectedId.value, pageParam),
  initialPageParam: 1,
  getNextPageParam: (lastPage, _pages, lastPageParam) => lastPage.length >= 20 ? lastPageParam + 1 : undefined,
  enabled: computed(() => prBranchesEnabled.value && !!prInfo.value && !prInfo.value.empty),
  retry: false, staleTime: 15_000,
})
const { data: prBranchPages, isPending: prBranchesPending, error: prBranchesError,
  hasNextPage: prHasNextPage, isFetchingNextPage: prFetchingMore } = prBranches
const prDefaultBranch = computed(() => prInfo.value && !prInfo.value.empty ? prInfo.value.defaultBranch ?? '' : '')
const prBranchNames = computed(() => [...new Set([
  prDefaultBranch.value,
  ...(prBranchPages.value?.pages.flat().map(branch => branch.name) ?? []),
].filter(Boolean))])
const prBranchFieldsDisabled = computed(() => busy.value || prInfoPending.value || !!prInfoError.value ||
  !!prInfo.value?.empty || (prBranchesPending.value && !prBranchNames.value.length))
const validPr = computed(() => !prBranchFieldsDisabled.value && !!prForm.value.title.trim() &&
  prBranchNames.value.includes(prForm.value.head) && prBranchNames.value.includes(prForm.value.base) &&
  prForm.value.head !== prForm.value.base && !prForm.value.head.includes(':'))

watch(selectedId, () => { page.value = 1; number.value = null; showDiff.value = false; copied.value = false; prForm.value = { title: '', body: '', head: '', base: '' } })
watch([selectedId, prBranchNames, prDefaultBranch, prBranchesEnabled], () => {
  if (!prBranchesEnabled.value) return
  const names = prBranchNames.value
  if (!names.includes(prForm.value.head)) prForm.value.head = ''
  if (!names.includes(prForm.value.base)) {
    prForm.value.base = prDefaultBranch.value || ''
  }
  if (prForm.value.head === prForm.value.base) prForm.value.head = ''
}, { immediate: true })
function openRepository(event: Event) {
  const id = (event.target as HTMLSelectElement).value
  if (!repositories.value?.some(item => item.id === id)) return
  error.value = ''; message.value = ''
  void router.push({ query: { repository: id === defaultRepository.value?.id ? undefined : id } })
}
watch(tab, () => { page.value = 1; number.value = null; showDiff.value = false; error.value = ''; message.value = '' })
function changePage(value: number) { page.value = value; number.value = null; showDiff.value = false }
function openPull(value: number) { number.value = value; showDiff.value = false; error.value = ''; message.value = '' }

const key = (kind: DataTab) => computed(() => ['repository', selectedId.value, kind, page.value])
const enabled = (kind: DataTab) => computed(() => ready.value && tab.value === kind)
const branches = useQuery({ queryKey: key('branches'), queryFn: () => repositoryApi.getBranches(selectedId.value, page.value), enabled: enabled('branches'), retry: false })
const commits = useQuery({ queryKey: key('commits'), queryFn: () => repositoryApi.getCommits(selectedId.value, page.value), enabled: computed(() => ready.value && tab.value === 'commits' && !commitSha.value), retry: false })
const pulls = useQuery({ queryKey: key('pulls'), queryFn: () => repositoryApi.getPullRequests(selectedId.value, page.value), enabled: enabled('pulls'), retry: false })
const { data: branchItems } = branches
const { data: commitItems } = commits
const { data: pullItems } = pulls
const activeQuery = computed(() => ({ branches, commits, pulls })[tab.value === 'code' ? 'branches' : tab.value])
const itemsLoading = computed(() => activeQuery.value.isPending.value)
const itemsError = computed(() => activeQuery.value.error.value)
const itemCount = computed(() => activeQuery.value.data.value?.length ?? 0)

const pull = useQuery({
  queryKey: computed(() => ['repository', selectedId.value, 'pull', number.value]),
  queryFn: () => repositoryApi.getPullRequest(selectedId.value, number.value!),
  enabled: computed(() => ready.value && tab.value === 'pulls' && number.value !== null),
  retry: false,
})
const { data: pullDetail, isPending: pullLoading, error: pullError, isFetching: pullFetching } = pull
const diff = useQuery({
  queryKey: computed(() => ['repository', selectedId.value, 'diff', number.value, pullDetail.value?.headCommitId]),
  queryFn: () => repositoryApi.getPullRequestDiff(selectedId.value, number.value!),
  enabled: computed(() => ready.value && tab.value === 'pulls' && number.value !== null && showDiff.value && !!pullDetail.value),
  retry: false,
})
const { data: diffText, isPending: diffLoading, error: diffError } = diff
const mergeable = computed(() => canManage.value && !!pullDetail.value && pullDetail.value.state === 'open' && !pullDetail.value.merged && /^(?:[a-fA-F0-9]{40}|[a-fA-F0-9]{64})$/.test(pullDetail.value.headCommitId))

function describe(err: unknown) { return err instanceof Error ? err.message : 'Не удалось выполнить операцию' }
function date(value: string) { const d = new Date(value); return value && !Number.isNaN(d.getTime()) ? d.toLocaleString('ru-RU') : '' }
function short(value: string) { return value.slice(0, 8) }
async function copyClone() {
  if (!current.value?.cloneUrl) return
  try { await navigator.clipboard.writeText(current.value.cloneUrl); copied.value = true }
  catch { error.value = 'Не удалось скопировать ссылку.' }
}
async function createPull() {
  if (!ready.value || !canWrite.value || !validPr.value || busy.value) return
  const id = selectedId.value
  busy.value = true; error.value = ''; message.value = ''
  try {
    const result = await repositoryApi.createPullRequest(id, { title: prForm.value.title.trim(), body: prForm.value.body.trim(), head: prForm.value.head.trim(), base: prForm.value.base.trim() })
    await client.invalidateQueries({ queryKey: ['repository', id] })
    if (id === selectedId.value) { prForm.value = { title: '', body: '', head: '', base: prDefaultBranch.value }; page.value = 1; openPull(result.number); message.value = 'Pull Request создан.' }
  } catch (err) { if (id === selectedId.value) error.value = describe(err) }
  finally { busy.value = false }
}
async function mergePull() {
  const item = pullDetail.value
  if (!item || !mergeable.value || !ready.value || busy.value || pullFetching.value) return
  if (!window.confirm(`Объединить Pull Request #${item.number}: ${item.head} → ${item.base}?`)) return
  const id = selectedId.value
  busy.value = true; error.value = ''; message.value = ''
  try {
    await repositoryApi.mergePullRequest(id, item.number, { headCommitId: item.headCommitId })
    await client.invalidateQueries({ queryKey: ['repository', id] })
    if (id === selectedId.value) message.value = 'Pull Request объединён.'
  } catch (err) {
    if (id === selectedId.value) error.value = describe(err)
    await client.invalidateQueries({ queryKey: ['repository', id, 'pull', item.number] })
  } finally { busy.value = false }
}
</script>

<template>
  <section class="min-w-0 space-y-4">
    <p v-if="permissionsLoading" class="text-sm text-muted-foreground">Загрузка…</p>
    <Alert v-else-if="permissionsError" variant="destructive"><AlertDescription>{{ permissionsError.message }}</AlertDescription></Alert>
    <!-- Project overview without repository access -->
    <template v-else-if="!canRead">
      <p v-if="summaryPending" class="text-sm text-muted-foreground">Загрузка…</p>
      <Alert v-else-if="summaryError" variant="destructive">
        <AlertDescription>{{ summaryError.message }}</AlertDescription>
      </Alert>
      <template v-else-if="summaryProject">
        <dl class="divide-y border-y text-sm">
          <div class="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 py-3">
            <dt class="text-muted-foreground">Владелец</dt>
            <dd class="min-w-0 break-words font-medium"><ProfileDisplayName :user-id="summaryProject.ownerId" /></dd>
          </div>
          <div class="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 py-3">
            <dt class="text-muted-foreground">Тип проекта</dt>
            <dd class="font-medium">{{ typeLabels[summaryProject.type] }}</dd>
          </div>
          <div class="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 py-3">
            <dt class="text-muted-foreground">Статус</dt>
            <dd><Badge variant="secondary">{{ statusLabels[summaryProject.status] }}</Badge></dd>
          </div>
          <div class="flex flex-wrap items-baseline justify-between gap-x-4 gap-y-1 py-3">
            <dt class="text-muted-foreground">Видимость</dt>
            <dd class="font-medium">{{ visibilityLabels[summaryProject.visibility] }}</dd>
          </div>
        </dl>
        <p class="flex items-start gap-2 text-sm text-muted-foreground">
          <Lock class="mt-0.5 size-4 shrink-0" aria-hidden="true" />
          <span>Исходный код доступен пользователям с соответствующими правами.</span>
        </p>
      </template>
    </template>
    <p v-else-if="listLoading" class="text-sm text-muted-foreground">Загрузка репозитория…</p>
    <Alert v-else-if="listError" variant="destructive"><AlertDescription>{{ listError.message }}</AlertDescription></Alert>
    <p v-else-if="!repositories?.length" class="text-sm text-muted-foreground">Репозиторий проекта ещё не создан.</p>
    <p v-else-if="!selected" class="text-sm text-muted-foreground">Репозиторий не найден. <button type="button" class="text-primary hover:underline" @click="router.replace({ query: {} })">Открыть основной</button></p>
    <label v-if="canRead && (repositories?.length ?? 0) > 1" class="flex flex-wrap items-center gap-2 text-sm">
      <span class="text-muted-foreground">Репозиторий</span>
      <select class="max-w-full rounded-md border bg-background px-2 py-1.5" :value="selectedId" :disabled="busy" @change="openRepository">
        <option v-if="!selected" value="" disabled>Выберите репозиторий</option>
        <option v-for="item in repositories" :key="item.id" :value="item.id">{{ item.name }}</option>
      </select>
    </label>
    <Alert v-if="error" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
    <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
    <Card v-if="canRead && !permissionsLoading && !permissionsError && !listError && current" class="min-w-0">
      <CardContent class="min-w-0 space-y-4">
        <Alert v-if="repoError" variant="destructive"><AlertDescription>{{ repoError.message }}</AlertDescription></Alert>
        <p v-if="!ready" class="text-sm text-muted-foreground">{{ repositoryStatusLabels[current.status] }}</p>
        <template v-else>
          <RepositoryBrowser v-if="tab === 'code'" :key="current.id" :repository-id="current.id" :repository-name="current.name">
            <template #actions>
              <details v-if="current.cloneUrl" class="relative">
                <summary class="cursor-pointer list-none rounded-md border px-3 py-1.5 text-sm font-medium hover:bg-muted/50">Клонировать</summary>
                <div class="absolute right-0 z-20 mt-2 w-72 max-w-[80vw] space-y-3 rounded-md border bg-popover p-3 text-popover-foreground shadow-sm sm:w-96">
                  <Label>HTTPS</Label>
                  <div class="flex items-center gap-2">
                    <code class="min-w-0 flex-1 break-all rounded border p-2 text-xs">{{ current.cloneUrl }}</code>
                    <Button variant="outline" size="sm" @click="copyClone">{{ copied ? 'Скопировано' : 'Копировать' }}</Button>
                  </div>
                  <code class="block break-all text-xs">git clone {{ current.cloneUrl }}</code>
                  <RouterLink class="text-sm text-primary hover:underline" to="/profile?tab=git">Настроить доступ к Git</RouterLink>
                </div>
              </details>
            </template>
          </RepositoryBrowser>
          <CommitDetails v-else-if="tab === 'commits' && commitSha" :key="`${current.id}:${commitSha}`" :project-id="projectId" :repository-id="current.id" :sha="commitSha" />
          <template v-else>
          <p v-if="itemsLoading" class="text-sm text-muted-foreground">Загрузка…</p>
          <Alert v-else-if="itemsError" variant="destructive"><AlertDescription>{{ itemsError.message }}</AlertDescription></Alert>
          <p v-else-if="!itemCount" class="text-sm text-muted-foreground">На этой странице нет записей.</p>
          <div v-else-if="tab === 'branches'" class="divide-y rounded-md border">
            <div v-for="item in branchItems" :key="item.name" class="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
              <RouterLink :to="{ query: { repository: selectedId, ref: item.name } }" class="break-all font-medium hover:underline">{{ item.name }}</RouterLink><code>{{ short(item.commit) }}</code><Badge v-if="item.protected" variant="secondary">Защищена</Badge>
            </div>
          </div>
          <div v-else-if="tab === 'commits'" class="divide-y rounded-md border">
            <div v-for="item in commitItems" :key="item.sha" class="space-y-1 p-3 text-sm">
              <RouterLink :to="{ query: { repository: selectedId, tab: 'commits', commit: item.sha } }" class="block whitespace-pre-wrap break-words font-medium text-primary hover:underline">{{ item.message || 'Без сообщения' }}</RouterLink>
              <p class="text-xs text-muted-foreground">{{ item.author }} · {{ date(item.createdAt) }} · <code>{{ short(item.sha) }}</code></p>
            </div>
          </div>
          <div v-else-if="tab === 'pulls'" class="divide-y rounded-md border">
            <button v-for="item in pullItems" :key="item.number" type="button" class="flex w-full flex-wrap items-center justify-between gap-2 p-3 text-left text-sm hover:bg-muted/50" :class="{ 'bg-muted': number === item.number }" :disabled="busy" @click="openPull(item.number)">
              <span class="break-words font-medium">#{{ item.number }} {{ item.title }}</span><Badge variant="secondary">{{ item.merged ? 'Объединён' : item.state }}</Badge>
            </button>
          </div>
          <div v-if="page > 1 || itemCount >= 20" class="flex items-center justify-between gap-2 text-sm">
            <Button variant="outline" size="sm" :disabled="busy || page <= 1" @click="changePage(page - 1)">Назад</Button>
            <span>Страница {{ page }}</span>
            <Button variant="outline" size="sm" :disabled="busy || itemsLoading || !!itemsError || itemCount < 20" @click="changePage(page + 1)">Далее</Button>
          </div>
          <template v-if="tab === 'pulls'">
            <div v-if="number !== null" class="min-w-0 space-y-3 rounded-md border p-3">
              <p v-if="pullLoading" class="text-sm text-muted-foreground">Загрузка Pull Request…</p>
              <Alert v-else-if="pullError" variant="destructive"><AlertDescription>{{ pullError.message }}</AlertDescription></Alert>
              <template v-else-if="pullDetail">
                <h3 class="break-words font-semibold">#{{ pullDetail.number }} {{ pullDetail.title }}</h3>
                <p class="break-all text-sm text-muted-foreground">{{ pullDetail.head }} → {{ pullDetail.base }} · {{ pullDetail.author }} · {{ pullDetail.merged ? 'Объединён' : pullDetail.state }}</p>
                <p class="whitespace-pre-wrap break-words text-sm">{{ pullDetail.body || 'Без описания' }}</p>
                <div class="flex flex-wrap gap-2">
                  <Button size="sm" variant="outline" @click="showDiff = !showDiff">{{ showDiff ? 'Скрыть diff' : 'Показать diff' }}</Button>
                  <Button v-if="mergeable" size="sm" :disabled="busy || pullFetching" @click="mergePull">Объединить</Button>
                </div>
                <template v-if="showDiff">
                  <p v-if="diffLoading" class="text-sm text-muted-foreground">Загрузка изменений…</p>
                  <Alert v-else-if="diffError" variant="destructive"><AlertDescription>{{ diffError.message }}</AlertDescription></Alert>
                  <pre v-else class="max-h-96 max-w-full overflow-auto rounded-md border bg-muted/40 p-3 font-mono text-xs">{{ diffText || 'Нет изменений' }}</pre>
                </template>
              </template>
            </div>
            <form v-if="canWrite" class="space-y-3 rounded-md border p-3" @submit.prevent="createPull">
              <h3 class="font-semibold">Новый Pull Request</h3>
              <div class="space-y-1"><Label for="pr-title">Название</Label><Input id="pr-title" v-model="prForm.title" required maxlength="255" :disabled="busy" /></div>
              <div class="space-y-1"><Label for="pr-body">Описание</Label><Textarea id="pr-body" v-model="prForm.body" maxlength="10000" :disabled="busy" /></div>
              <div class="grid gap-3 sm:grid-cols-2">
                <div class="min-w-0 space-y-1">
                  <Label for="pr-head">Исходная ветка</Label>
                  <select id="pr-head" v-model="prForm.head" required :disabled="prBranchFieldsDisabled" class="h-9 w-full min-w-0 rounded-md border border-input bg-background px-3 text-sm disabled:opacity-50">
                    <option value="" disabled>Выберите ветку</option>
                    <option v-for="branch in prBranchNames" :key="branch" :value="branch" :disabled="branch === prForm.base">{{ branch }}</option>
                  </select>
                </div>
                <div class="min-w-0 space-y-1">
                  <Label for="pr-base">Целевая ветка</Label>
                  <select id="pr-base" v-model="prForm.base" required :disabled="prBranchFieldsDisabled" class="h-9 w-full min-w-0 rounded-md border border-input bg-background px-3 text-sm disabled:opacity-50">
                    <option value="" disabled>Выберите ветку</option>
                    <option v-for="branch in prBranchNames" :key="branch" :value="branch" :disabled="branch === prForm.head">{{ branch }}</option>
                  </select>
                </div>
              </div>
              <p v-if="prInfoPending || (prInfo && !prInfo.empty && prBranchesPending)" class="text-xs text-muted-foreground">Загрузка веток…</p>
              <p v-else-if="prInfoError" class="text-xs text-destructive">Не удалось загрузить репозиторий. <button type="button" class="underline" :disabled="busy" @click="prBrowser.refetch()">Повторить</button></p>
              <p v-else-if="prInfo?.empty" class="text-xs text-muted-foreground">В репозитории пока нет веток.</p>
              <p v-else-if="prBranchesError" class="text-xs text-destructive">Не удалось загрузить все ветки. <button type="button" class="underline" :disabled="busy" @click="prBranches.refetch()">Повторить</button></p>
              <p v-else-if="!prHasNextPage && prBranchNames.length < 2" class="text-xs text-muted-foreground">Для Pull Request нужны две разные ветки.</p>
              <div v-if="prHasNextPage" class="flex">
                <button type="button" class="text-xs text-primary hover:underline disabled:opacity-50" :disabled="busy || prFetchingMore" @click="prBranches.fetchNextPage()">{{ prFetchingMore ? 'Загрузка…' : 'Ещё ветки' }}</button>
              </div>
              <Button type="submit" :disabled="busy || !validPr">Создать Pull Request</Button>
            </form>
          </template>
          </template>
        </template>
      </CardContent>
    </Card>
  </section>
</template>
