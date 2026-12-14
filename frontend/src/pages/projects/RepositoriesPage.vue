<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import RepositoryBrowser from '@/widgets/repository-browser/RepositoryBrowser.vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { usePermissions } from '@/entities/access/access'
import { repositoryApi } from '@/entities/repository/api'
import { repositoryStatusLabels, type Repository, type CreatePullRequestRequest } from '@/entities/repository/types'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const route = useRoute()
const router = useRouter()
const projectId = computed(() => String(route.params.id ?? ''))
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
const selectedId = computed<string>({
  get: () => typeof route.query.repository === 'string' ? route.query.repository : (repositories.value?.[0]?.id ?? ''),
  set: (value) => { void router.push({ query: { ...route.query, repository: value || undefined, ref: undefined, path: undefined, file: undefined } }) },
})
watch(repositories, (items) => {
  if (items?.length && typeof route.query.repository !== 'string') {
    void router.replace({ query: { ...route.query, repository: items[0]!.id } })
  }
}, { immediate: true })
const selected = computed(() => repositories.value?.find(r => r.id === selectedId.value))
const detail = useQuery({
  queryKey: computed(() => ['repository', selectedId.value]),
  queryFn: () => repositoryApi.getById(selectedId.value),
  enabled: computed(() => canRead.value && Boolean(selected.value)),
  retry: false,
  refetchInterval: 5000,
})
const { data: repo, error: repoError, isFetching: repoFetching } = detail
const current = computed(() => selected.value ? (repo.value?.id === selectedId.value ? repo.value : selected.value) : undefined)
const ready = computed(() => canRead.value && current.value?.status === 'READY')
const tabs = [
  { id: 'code', label: 'Код' },
  { id: 'branches', label: 'Ветки' }, { id: 'commits', label: 'Коммиты' },
  { id: 'issues', label: 'Issues' }, { id: 'pulls', label: 'Pull Requests' },
] as const
type Tab = typeof tabs[number]['id']
type DataTab = Exclude<Tab, 'code'>
const tab = ref<Tab>('code')
const page = ref(1)
const number = ref<number | null>(null)
const showDiff = ref(false)
const name = ref('')
const error = ref('')
const message = ref('')
const busy = ref(false)
const copied = ref(false)
const prForm = ref<CreatePullRequestRequest>({ title: '', body: '', head: '', base: 'main' })
const validName = computed(() => /^[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}$/.test(name.value.trim()) && !/\.(git|wiki)$/i.test(name.value.trim()))
const validPr = computed(() => !!prForm.value.title.trim() && !!prForm.value.head.trim() && !!prForm.value.base.trim() && prForm.value.head.trim() !== prForm.value.base.trim() && !prForm.value.head.includes(':'))

watch(projectId, () => { selectedId.value = ''; name.value = ''; error.value = ''; message.value = '' })
watch(selectedId, () => { tab.value = 'code'; page.value = 1; number.value = null; showDiff.value = false; copied.value = false; prForm.value = { title: '', body: '', head: '', base: 'main' } })
function openRepository(item: Repository) { if (selectedId.value !== item.id) selectedId.value = item.id; else { tab.value = 'code'; void router.push({ query: { ...route.query, repository: item.id, ref: undefined, path: undefined, file: undefined } }) }; error.value = ''; message.value = '' }
function changeTab(value: Tab) { tab.value = value; page.value = 1; number.value = null; showDiff.value = false; error.value = ''; message.value = '' }
function changePage(value: number) { page.value = value; number.value = null; showDiff.value = false }
function openPull(value: number) { number.value = value; showDiff.value = false; error.value = ''; message.value = '' }

const key = (kind: DataTab) => computed(() => ['repository', selectedId.value, kind, page.value])
const enabled = (kind: DataTab) => computed(() => ready.value && tab.value === kind)
const branches = useQuery({ queryKey: key('branches'), queryFn: () => repositoryApi.getBranches(selectedId.value, page.value), enabled: enabled('branches'), retry: false })
const commits = useQuery({ queryKey: key('commits'), queryFn: () => repositoryApi.getCommits(selectedId.value, page.value), enabled: enabled('commits'), retry: false })
const issues = useQuery({ queryKey: key('issues'), queryFn: () => repositoryApi.getIssues(selectedId.value, page.value), enabled: enabled('issues'), retry: false })
const pulls = useQuery({ queryKey: key('pulls'), queryFn: () => repositoryApi.getPullRequests(selectedId.value, page.value), enabled: enabled('pulls'), retry: false })
const { data: branchItems } = branches
const { data: commitItems } = commits
const { data: issueItems } = issues
const { data: pullItems } = pulls
const activeQuery = computed(() => ({ branches, commits, issues, pulls })[tab.value === 'code' ? 'branches' : tab.value])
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
async function createRepository() {
  if (!canManage.value || !validName.value || busy.value) return
  const pid = projectId.value
  busy.value = true; error.value = ''; message.value = ''
  try {
    const created = await repositoryApi.create(pid, { name: name.value.trim() })
    await client.invalidateQueries({ queryKey: ['repositories', pid] })
    if (pid === projectId.value) { name.value = ''; selectedId.value = created.id; message.value = 'Запрос на создание репозитория принят.' }
  } catch (err) { if (pid === projectId.value) error.value = describe(err) }
  finally { busy.value = false }
}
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
    if (id === selectedId.value) { prForm.value = { title: '', body: '', head: '', base: 'main' }; page.value = 1; openPull(result.number); message.value = 'Pull Request создан.' }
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
    <Card>
      <CardHeader><CardTitle>Репозитории</CardTitle><CardDescription>Git-репозитории проекта</CardDescription></CardHeader>
      <CardContent class="space-y-4">
        <p v-if="permissionsLoading" class="text-sm text-muted-foreground">Проверяем права доступа…</p>
        <Alert v-else-if="permissionsError" variant="destructive"><AlertDescription>{{ permissionsError.message }}</AlertDescription></Alert>
        <p v-else-if="!canRead" class="text-sm text-muted-foreground">Нет доступа к репозиториям проекта.</p>
        <template v-else>
          <form v-if="canManage" class="space-y-2" @submit.prevent="createRepository">
            <Label for="repo-name">Новый репозиторий</Label>
            <div class="flex flex-wrap gap-2">
              <Input id="repo-name" v-model="name" class="min-w-36 flex-1" maxlength="64" placeholder="backend" :disabled="busy" required />
              <Button type="submit" :disabled="busy || !validName">Создать</Button>
            </div>
            <p class="text-xs text-muted-foreground">До 64 символов: латиница, цифры, точка, дефис и подчёркивание. Начало — буква или цифра.</p>
          </form>
          <p v-if="listLoading" class="text-sm text-muted-foreground">Загрузка…</p>
          <Alert v-else-if="listError" variant="destructive"><AlertDescription>{{ listError.message }}</AlertDescription></Alert>
          <p v-else-if="!repositories?.length" class="text-sm text-muted-foreground">Репозиториев пока нет. Список обновляется автоматически.</p>
          <div v-else class="divide-y rounded-md border">
            <button v-for="item in repositories" :key="item.id" type="button" class="flex w-full flex-wrap items-center justify-between gap-2 p-3 text-left hover:bg-muted/50" :class="{ 'bg-muted': selectedId === item.id }" :disabled="busy" @click="openRepository(item)">
              <span class="min-w-0 break-all font-medium">{{ item.ownerUsername }}/{{ item.name }}</span>
              <Badge variant="secondary">{{ repositoryStatusLabels[item.status] }}</Badge>
            </button>
          </div>
          <Button variant="outline" size="sm" @click="list.refetch()">Обновить список</Button>
        </template>
      </CardContent>
    </Card>
    <Alert v-if="error" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
    <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
    <Card v-if="canRead && current" class="min-w-0">
      <CardHeader><CardTitle class="break-all">{{ current.name }}</CardTitle><CardDescription>{{ repositoryStatusLabels[current.status] }}</CardDescription></CardHeader>
      <CardContent class="min-w-0 space-y-4">
        <Alert v-if="repoError" variant="destructive"><AlertDescription>{{ repoError.message }}</AlertDescription></Alert>
        <div v-if="current.cloneUrl" class="space-y-2">
          <Label>Клонирование по HTTPS</Label>
          <div class="flex flex-wrap items-center gap-2">
            <code class="min-w-0 flex-1 break-all rounded-md border bg-muted/50 p-2 text-xs">{{ current.cloneUrl }}</code>
            <Button variant="outline" size="sm" @click="copyClone">{{ copied ? 'Скопировано' : 'Копировать' }}</Button>
          </div>
          <code class="block break-all text-xs">git clone {{ current.cloneUrl }}</code>
          <RouterLink class="text-sm text-primary underline" to="/settings/git">Управление паролем Git</RouterLink>
        </div>
        <p v-if="!ready" class="text-sm text-muted-foreground">{{ current.status === 'SYNC_ERROR' ? 'Синхронизация не завершилась. Backend повторит попытку.' : 'Ожидаем создания репозитория в Gitea.' }}</p>
        <template v-else>
          <div class="flex flex-wrap gap-2 border-b pb-3">
            <Button v-for="item in tabs" :key="item.id" size="sm" :variant="tab === item.id ? 'default' : 'outline'" :disabled="busy" @click="changeTab(item.id)">{{ item.label }}</Button>
            <Button v-if="tab !== 'code'" variant="ghost" size="sm" :disabled="repoFetching" @click="activeQuery.refetch()">Обновить</Button>
          </div>
          <RepositoryBrowser v-if="tab === 'code'" :key="current.id" :repository-id="current.id" :repository-name="current.name" />
          <template v-else>
          <p v-if="itemsLoading" class="text-sm text-muted-foreground">Загрузка…</p>
          <Alert v-else-if="itemsError" variant="destructive"><AlertDescription>{{ itemsError.message }}</AlertDescription></Alert>
          <p v-else-if="!itemCount" class="text-sm text-muted-foreground">На этой странице нет записей.</p>
          <div v-else-if="tab === 'branches'" class="divide-y rounded-md border">
            <div v-for="item in branchItems" :key="item.name" class="flex flex-wrap items-center justify-between gap-2 p-3 text-sm">
              <span class="break-all font-medium">{{ item.name }}</span><code>{{ short(item.commit) }}</code><Badge v-if="item.protected" variant="secondary">Защищена</Badge>
            </div>
          </div>
          <div v-else-if="tab === 'commits'" class="divide-y rounded-md border">
            <div v-for="item in commitItems" :key="item.sha" class="space-y-1 p-3 text-sm">
              <p class="whitespace-pre-wrap break-words font-medium">{{ item.message }}</p><p class="text-xs text-muted-foreground">{{ item.author }} · {{ date(item.createdAt) }} · <code>{{ short(item.sha) }}</code></p>
            </div>
          </div>
          <div v-else-if="tab === 'issues'" class="divide-y rounded-md border">
            <details v-for="item in issueItems" :key="item.number" class="p-3 text-sm">
              <summary class="cursor-pointer break-words font-medium">#{{ item.number }} {{ item.title }} <Badge variant="secondary">{{ item.state }}</Badge></summary>
              <p class="mt-2 text-xs text-muted-foreground">{{ item.author }} · {{ date(item.createdAt) }}</p><p class="mt-2 whitespace-pre-wrap break-words">{{ item.body || 'Без описания' }}</p>
            </details>
          </div>
          <div v-else-if="tab === 'pulls'" class="divide-y rounded-md border">
            <button v-for="item in pullItems" :key="item.number" type="button" class="flex w-full flex-wrap items-center justify-between gap-2 p-3 text-left text-sm hover:bg-muted/50" :class="{ 'bg-muted': number === item.number }" :disabled="busy" @click="openPull(item.number)">
              <span class="break-words font-medium">#{{ item.number }} {{ item.title }}</span><Badge variant="secondary">{{ item.merged ? 'Объединён' : item.state }}</Badge>
            </button>
          </div>
          <div class="flex items-center justify-between gap-2 text-sm">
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
                <div class="space-y-1"><Label for="pr-head">Исходная ветка</Label><Input id="pr-head" v-model="prForm.head" required maxlength="255" placeholder="feature/example" :disabled="busy" /></div>
                <div class="space-y-1"><Label for="pr-base">Целевая ветка</Label><Input id="pr-base" v-model="prForm.base" required maxlength="255" :disabled="busy" /></div>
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
