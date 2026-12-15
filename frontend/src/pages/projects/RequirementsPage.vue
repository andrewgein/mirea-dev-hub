<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import ReviewDialog from './ReviewDialog.vue'
import CommitPicker from './CommitPicker.vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoles } from '@/entities/session/roles'
import { usePermissions } from '@/entities/access/access'
import { canReadReview } from '@/entities/access/policy'
import { repositoryApi } from '@/entities/repository/api'
import { reviewApi } from '@/entities/review/api'
import { decisionLabels, requirementStatusLabels as labels, type RequirementDecision, type Requirement } from '@/entities/review/types'
import { ApiError } from '@/shared/api/client'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const route = useRoute()
const projectId = computed(() => String(route.params.id ?? ''))
const cache = useQueryClient()
const { isReviewer: reviewer, isPending: sessionPending, error: sessionError } = useRoles()
const { hasPermission, isPending: permissionsPending, error: permissionsError } = usePermissions(projectId)
const canRead = computed(() => canReadReview(hasPermission, reviewer.value))
const canReview = computed(() => canRead.value && reviewer.value)
const canWrite = computed(() => canRead.value && hasPermission('WRITE_REPOSITORY'))
const page = ref(0)
const selectedId = computed(() => typeof route.query.requirement === 'string' ? route.query.requirement : '')
const historyPage = ref(0)
const { data: requirements, isFetching: listLoading, error: listError, refetch: reloadList } = useQuery({
  queryKey: computed(() => ['requirements', projectId.value, page.value]),
  queryFn: () => reviewApi.getRequirements(projectId.value, page.value),
  enabled: computed(() => canRead.value && !selectedId.value), retry: false, refetchInterval: 10000,
})
const { data: progress, error: progressError } = useQuery({
  queryKey: computed(() => ['requirement-progress', projectId.value]),
  queryFn: () => reviewApi.getRequirementProgress(projectId.value),
  enabled: computed(() => canRead.value && !selectedId.value), retry: false, refetchInterval: 10000,
})
const { data: selected, isFetching: detailLoading, error: detailError, refetch: reloadDetail } = useQuery({
  queryKey: computed(() => ['requirement', projectId.value, selectedId.value]),
  queryFn: () => reviewApi.getRequirement(projectId.value, selectedId.value),
  enabled: computed(() => canRead.value && !!selectedId.value), retry: false, refetchInterval: 10000,
})
const { data: history, isFetching: historyLoading, error: historyError } = useQuery({
  queryKey: computed(() => ['requirement-history', projectId.value, selectedId.value, historyPage.value]),
  queryFn: () => reviewApi.getHistory(projectId.value, selectedId.value, historyPage.value),
  enabled: computed(() => canRead.value && !!selectedId.value), retry: false,
})
const { data: pull, isFetching: pullLoading, error: pullError, refetch: reloadPull } = useQuery({
  queryKey: computed(() => ['requirement-pull', projectId.value, selectedId.value, selected.value?.pullRequestNumber]),
  queryFn: () => reviewApi.getPullRequest(projectId.value, selectedId.value),
  enabled: computed(() => canRead.value && !!selectedId.value && selected.value?.pullRequestNumber != null),
  retry: false, refetchInterval: 10000,
})
const { data: repositories, isFetching: repositoriesLoading, error: repositoriesError } = useQuery({
  queryKey: computed(() => ['repositories', projectId.value]),
  queryFn: () => repositoryApi.getAll(projectId.value),
  enabled: computed(() => canRead.value && hasPermission('READ_REPOSITORY')), retry: false, refetchInterval: 10000,
})
const readyRepositories = computed(() => repositories.value?.filter(repo => repo.status === 'READY') ?? [])
const form = reactive({ repositoryId: '', title: '', description: '', mandatory: true })
const showCreate = ref(false)
const selectedRepositoryId = computed(() => {
  if (!hasPermission('READ_REPOSITORY') || repositoriesError.value) return ''
  if (readyRepositories.value.length === 1) return readyRepositories.value[0]?.id ?? ''
  return readyRepositories.value.some(repo => repo.id === form.repositoryId) ? form.repositoryId : ''
})
const editingSubmission = ref(false)
const editVersion = ref<number | null>(null)
const historyExpanded = ref(false)
const submissionComment = ref('')
const submissionCommit = ref<{ branch: string; commitSha: string } | null>(null)
const decision = ref<RequirementDecision | ''>('')
const comment = ref('')
const saving = ref(false)
const error = ref('')
const success = ref('')
const canCreate = computed(() => canReview.value && !!selectedRepositoryId.value && !!form.title.trim() && form.title.length <= 255 && !!form.description.trim() && form.description.length <= 10000)
const canSubmit = computed(() => canWrite.value && !!selected.value && !detailError.value && ['OPEN', 'SUBMITTED'].includes(selected.value.status) && selected.value.issueNumber !== null)
const showSubmissionForm = computed(() => canSubmit.value && (selected.value?.status === 'OPEN' || editingSubmission.value))
const validSubmission = computed(() => !!submissionCommit.value && submissionComment.value.length <= 2000)
const decisions = computed<RequirementDecision[]>(() => {
  if (!canReview.value || !selected.value || detailError.value) return []
  if (selected.value.status === 'OPEN') return ['WAIVE']
  if (selected.value.status === 'SUBMITTED') return selected.value.submittedCommitSha || (pull.value?.merged && !pullError.value) ? ['ACCEPT', 'RETURN', 'WAIVE'] : ['RETURN', 'WAIVE']
  return []
})
const canDecide = computed(() => !!decision.value && decisions.value.includes(decision.value) && comment.value.length <= 2000 && (decision.value === 'ACCEPT' || !!comment.value.trim()))
const actionLabels: Record<string, string> = { CREATED: 'Создано', SUBMITTED: 'Отправлено на проверку', ACCEPT: 'Принято', RETURN: 'Возвращено', WAIVE: 'Снято', WITHDRAWN: 'Отозвано с проверки' }
function date(value: string) { return new Date(value).toLocaleString('ru-RU') }
function resetCreate() { Object.assign(form, { repositoryId: '', title: '', description: '', mandatory: true }); showCreate.value = false }
watch(projectId, () => { page.value = 0; resetCreate(); error.value = ''; success.value = '' })
watch(selectedId, () => { editingSubmission.value = false; editVersion.value = null; historyExpanded.value = false; historyPage.value = 0; submissionComment.value = ''; submissionCommit.value = null; decision.value = ''; comment.value = ''; error.value = ''; success.value = '' }, { flush: 'sync' })
watch(decisions, options => { if (decision.value && !options.includes(decision.value)) decision.value = '' })

async function refresh(pid: string, requirement?: Requirement) {
  if (requirement) cache.setQueryData(['requirement', pid, requirement.id], requirement)
  await Promise.all([
    cache.invalidateQueries({ queryKey: ['requirements', pid] }),
    cache.invalidateQueries({ queryKey: ['requirement-progress', pid] }),
    cache.invalidateQueries({ queryKey: ['requirement', pid] }),
    cache.invalidateQueries({ queryKey: ['requirement-history', pid] }),
    cache.invalidateQueries({ queryKey: ['requirement-pull', pid] }),
  ])
}
async function create() {
  if (!canCreate.value || saving.value) return
  const pid = projectId.value
  saving.value = true; error.value = ''; success.value = ''
  try {
    const result = await reviewApi.createRequirement(pid, { repositoryId: selectedRepositoryId.value, title: form.title.trim(), description: form.description.trim(), mandatory: form.mandatory })
    if (pid === projectId.value) { resetCreate(); page.value = 0; success.value = 'Требование создано.' }
    await refresh(pid, result)
  } catch (err) { if (pid === projectId.value) error.value = err instanceof Error ? err.message : 'Не удалось создать требование.' }
  finally { saving.value = false }
}
function startEditing() {
  const snapshot = selected.value
  if (!snapshot || snapshot.status !== 'SUBMITTED' || !canSubmit.value || saving.value) return
  submissionComment.value = snapshot.submissionComment ?? ''
  submissionCommit.value = snapshot.submittedCommitSha && snapshot.submittedBranch
    ? { branch: snapshot.submittedBranch, commitSha: snapshot.submittedCommitSha }
    : null
  editVersion.value = snapshot.version
  editingSubmission.value = true
  error.value = ''; success.value = ''
}
function cancelEditing() {
  editingSubmission.value = false
  editVersion.value = null
  submissionCommit.value = null
  submissionComment.value = ''
}
watch(() => selected.value?.status, (status, previous) => {
  if (previous === 'SUBMITTED' && status !== 'SUBMITTED') cancelEditing()
}, { flush: 'sync' })
async function withdrawSubmission() {
  const snapshot = selected.value
  if (!snapshot || snapshot.status !== 'SUBMITTED' || !canSubmit.value || saving.value) return
  if (!window.confirm('Отозвать исправление с проверки? Требование снова станет открытым.')) return
  const pid = projectId.value
  saving.value = true; error.value = ''; success.value = ''
  try {
    const result = await reviewApi.withdrawSubmission(pid, snapshot.id, snapshot.version)
    if (pid === projectId.value && selectedId.value === snapshot.id) {
      cancelEditing(); historyPage.value = 0; success.value = 'Исправление отозвано с проверки.'
    }
    await refresh(pid, result)
  } catch (err) {
    if (pid === projectId.value && selectedId.value === snapshot.id) error.value = err instanceof Error ? err.message : 'Не удалось отозвать исправление.'
    if (err instanceof ApiError && err.status === 409) await refresh(pid)
  } finally { saving.value = false }
}
async function submit() {
  const snapshot = selected.value
  if (!snapshot || !showSubmissionForm.value || !submissionCommit.value || !validSubmission.value || saving.value) return
  const pid = projectId.value
  saving.value = true; error.value = ''; success.value = ''
  try {
    const result = await reviewApi.submitRequirement(pid, snapshot.id, { ...submissionCommit.value, comment: submissionComment.value.trim() || null, expectedVersion: editVersion.value ?? snapshot.version })
    if (pid === projectId.value && selectedId.value === snapshot.id) { const wasEditing = editingSubmission.value; cancelEditing(); historyPage.value = 0; success.value = wasEditing ? 'Исправление обновлено.' : 'Требование отправлено на проверку.' }
    await refresh(pid, result)
  } catch (err) {
    if (pid === projectId.value && selectedId.value === snapshot.id) error.value = err instanceof Error ? err.message : 'Не удалось отправить требование.'
    if (err instanceof ApiError && err.status === 409) await refresh(pid)
  } finally { saving.value = false }
}
async function decide() {
  const snapshot = selected.value
  const choice = decision.value
  if (!snapshot || !choice || !canDecide.value || saving.value) return
  if (!window.confirm(`${decisionLabels[choice]}?`)) return
  const pid = projectId.value
  saving.value = true; error.value = ''; success.value = ''
  try {
    const result = await reviewApi.decideRequirement(pid, snapshot.id, { decision: choice, comment: comment.value.trim() || null, expectedVersion: snapshot.version })
    if (pid === projectId.value && selectedId.value === snapshot.id) { decision.value = ''; comment.value = ''; historyPage.value = 0; success.value = 'Решение сохранено.' }
    await refresh(pid, result)
  } catch (err) {
    if (pid === projectId.value && selectedId.value === snapshot.id) error.value = err instanceof Error ? err.message : 'Не удалось сохранить решение.'
    if (err instanceof ApiError && err.status === 409) await refresh(pid)
  } finally { saving.value = false }
}
</script>

<template>
  <section class="min-w-0 space-y-4">
    <Card v-if="!selectedId">
      <CardContent class="space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h2 class="text-lg font-semibold">Требования</h2>
          <Button v-if="canReview" size="sm" variant="outline" :disabled="saving" @click="showCreate = true">Добавить</Button>
        </div>
        <p v-if="sessionPending || permissionsPending" class="text-sm text-muted-foreground">Загрузка прав доступа…</p>
        <Alert v-else-if="sessionError || permissionsError" variant="destructive"><AlertTitle>Не удалось проверить доступ</AlertTitle><AlertDescription>{{ sessionError?.message || permissionsError?.message }}</AlertDescription></Alert>
        <p v-else-if="!canRead" class="text-sm text-muted-foreground">У вас нет доступа к требованиям проекта.</p>
        <template v-else>
          <Alert v-if="error" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
          <Alert v-if="success"><AlertDescription>{{ success }}</AlertDescription></Alert>
          <ReviewDialog v-model="showCreate" title="Новое требование" :busy="saving">
          <form v-if="canReview" class="space-y-3" @submit.prevent="create">
            <p v-if="!hasPermission('READ_REPOSITORY')" class="text-sm text-muted-foreground">Нет доступа к репозиторию проекта.</p>
            <Alert v-else-if="repositoriesError" variant="destructive"><AlertDescription>{{ repositoriesError.message }}</AlertDescription></Alert>
            <p v-else-if="repositoriesLoading && !repositories" class="text-sm text-muted-foreground">Загрузка репозиториев…</p>
            <p v-else-if="!readyRepositories.length" class="text-sm text-muted-foreground">В проекте пока нет готового репозитория.</p>
            <template v-else-if="readyRepositories.length > 1">
              <Label for="review-repo">Репозиторий</Label>
              <select id="review-repo" v-model="form.repositoryId" required class="h-9 w-full rounded-md border bg-background px-2 text-sm">
                <option value="" disabled>Выберите репозиторий</option>
                <option v-for="repo in readyRepositories" :key="repo.id" :value="repo.id">{{ repo.name }}</option>
              </select>
            </template>
            <Label for="review-title">Название</Label><Input id="review-title" v-model="form.title" required maxlength="255" />
            <Label for="review-description">Описание</Label><Textarea id="review-description" v-model="form.description" required maxlength="10000" rows="4" />
            <label class="flex items-center gap-2 text-sm"><input v-model="form.mandatory" type="checkbox" /> Обязательное требование</label>
            <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
            <Button type="submit" :disabled="saving || !canCreate">Создать</Button>
          </form>
          </ReviewDialog>
          <div v-if="progress && !progressError && progress.total > 0" class="flex items-center gap-3">
            <span class="text-lg font-semibold tabular-nums">{{ progress.completed }}/{{ progress.total }}</span>
            <div class="min-w-0 flex-1 space-y-1">
              <p class="text-xs text-muted-foreground">Обязательных требований выполнено</p>
              <div class="h-1.5 overflow-hidden rounded-full bg-muted"><div class="h-full rounded-full bg-primary" :style="{ width: `${100 * progress.completed / progress.total}%` }" /></div>
            </div>
          </div>
          <Alert v-if="listError" variant="destructive"><AlertDescription>{{ listError.message }} <Button variant="ghost" size="sm" :disabled="listLoading" @click="reloadList()">Повторить</Button></AlertDescription></Alert>
          <p v-else-if="listLoading && !requirements" class="text-sm text-muted-foreground">Загрузка…</p>
          <p v-else-if="!requirements?.content.length" class="text-sm text-muted-foreground">Требований пока нет.</p>
          <RouterLink v-for="item in requirements?.content ?? []" :key="item.id" :to="{ query: { requirement: item.id } }" class="block w-full space-y-1 border-b border-border px-2 py-3 text-left hover:bg-muted/50">
            <div class="flex flex-wrap items-center justify-between gap-2"><span class="break-all font-medium">{{ item.title }}</span><Badge variant="secondary">{{ labels[item.status] }}</Badge></div>
            <p class="text-xs text-muted-foreground">{{ item.mandatory ? 'Обязательное' : 'Необязательное' }}</p>
          </RouterLink>
          <div v-if="page > 0 || (requirements?.page.totalPages ?? 0) > 1" class="flex items-center justify-between gap-2 text-sm"><Button variant="outline" size="sm" :disabled="page === 0 || listLoading" @click="page--">Назад</Button><span>{{ page + 1 }} / {{ Math.max(1, requirements?.page.totalPages ?? 1) }}</span><Button variant="outline" size="sm" :disabled="!requirements || page + 1 >= requirements.page.totalPages || listLoading" @click="page++">Далее</Button></div>
        </template>
      </CardContent>
    </Card>
    <RouterLink v-if="selectedId" :to="{ query: {} }" class="inline-block text-sm text-primary hover:underline">← К рассмотрению проекта</RouterLink>
    <Card v-if="selectedId && canRead">
      <CardHeader><div class="flex items-center justify-between gap-2"><CardTitle class="break-all">{{ selected?.title ?? 'Требование' }}</CardTitle><Button v-if="detailError" variant="ghost" size="sm" :disabled="detailLoading" @click="reloadDetail()">Повторить</Button></div></CardHeader>
      <CardContent class="space-y-4">
        <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
        <Alert v-if="success"><AlertDescription>{{ success }}</AlertDescription></Alert>
        <Alert v-if="detailError" variant="destructive"><AlertDescription>{{ detailError.message }}</AlertDescription></Alert>
        <p v-else-if="!selected" class="text-sm text-muted-foreground">Загрузка…</p>
        <template v-else>
          <Badge variant="secondary">{{ labels[selected.status] }}</Badge>
          <p class="whitespace-pre-wrap break-words text-sm">{{ selected.description }}</p>
          <p class="text-xs text-muted-foreground">{{ selected.mandatory ? 'Обязательное' : 'Необязательное' }}</p>
          <p v-if="hasPermission('READ_REPOSITORY') && (repositories?.length ?? 0) > 1" class="break-all text-xs text-muted-foreground">Репозиторий: {{ repositories?.find(repo => repo.id === selected?.repositoryId)?.name ?? 'Недоступен' }}</p>
          <p v-if="selected.decisionComment" class="whitespace-pre-wrap break-words rounded-md bg-muted p-3 text-sm">Решение: {{ selected.decisionComment }}</p>
          <div v-if="selected.submittedCommitSha && !editingSubmission" class="space-y-2 rounded-md border p-3 text-sm">
            <p class="font-medium">{{ selected.status === 'OPEN' ? 'Предыдущая отправка' : 'Отправленное исправление' }}</p>
            <p class="break-all text-xs text-muted-foreground">{{ selected.submittedBranch }} · <RouterLink v-if="hasPermission('READ_REPOSITORY')" :to="{ path: `/projects/${projectId}`, query: { repository: selected.repositoryId, tab: 'commits', commit: selected.submittedCommitSha } }" class="text-primary hover:underline">{{ selected.submittedCommitSha.slice(0, 12) }}</RouterLink><span v-else>{{ selected.submittedCommitSha.slice(0, 12) }}</span></p>
            <p v-if="selected.submissionComment" class="whitespace-pre-wrap break-words">{{ selected.submissionComment }}</p>
          </div>
          <div v-else-if="selected.pullRequestNumber !== null && !editingSubmission" class="space-y-2 rounded-md border p-3 text-sm">
            <div class="flex items-center justify-between gap-2"><p class="font-medium">Pull Request #{{ selected.pullRequestNumber }}</p><Button v-if="pullError" variant="ghost" size="sm" :disabled="pullLoading" @click="reloadPull()">Повторить</Button></div>
            <p v-if="pullError" class="text-destructive">{{ pullError.message }}</p>
            <p v-else-if="pullLoading && !pull">Загрузка…</p>
            <template v-if="pull && !pullError"><p class="break-words">{{ pull.title }}</p><p class="break-all text-muted-foreground">{{ pull.headRef }} → {{ pull.baseRef }}</p><Badge variant="secondary">{{ pull.merged ? 'Слит' : pull.state === 'open' ? 'Открыт' : 'Закрыт' }}</Badge></template>
          </div>
          <p v-if="selected.issueNumber === null && selected.status === 'OPEN'" class="text-sm text-muted-foreground">Дождитесь создания Issue в Gitea перед отправкой на проверку.</p>
          <div v-if="selected.status === 'SUBMITTED' && !editingSubmission" class="space-y-2">
            <p class="text-sm text-muted-foreground">{{ canSubmit ? 'Исправление отправлено. Ожидается решение эксперта.' : 'Ожидается решение эксперта.' }}</p>
            <div v-if="canSubmit" class="flex flex-wrap gap-2">
              <Button type="button" variant="outline" :disabled="saving" @click="startEditing">Изменить исправление</Button>
              <Button type="button" variant="outline" class="text-destructive hover:text-destructive" :disabled="saving" @click="withdrawSubmission">Отозвать с проверки</Button>
            </div>
          </div>
          <form v-if="showSubmissionForm" class="space-y-3 border-t pt-4" @submit.prevent="submit">
            <p v-if="editingSubmission" class="font-medium">Изменение исправления</p>
            <p v-if="editingSubmission && selected.version !== editVersion" class="text-sm text-destructive">Требование изменилось. Отмените редактирование и откройте его заново.</p>
            <CommitPicker :key="selected.id" v-model="submissionCommit" :repository-id="selected.repositoryId" :disabled="saving" />
            <Label for="review-submission-comment">Комментарий (необязательно)</Label>
            <Textarea id="review-submission-comment" v-model="submissionComment" maxlength="2000" rows="3" placeholder="Опишите выполненные изменения" />
            <div class="flex flex-wrap gap-2">
              <Button type="submit" :disabled="saving || !validSubmission || (editingSubmission && selected.version !== editVersion)">{{ editingSubmission ? 'Сохранить изменения' : 'Отправить на проверку' }}</Button>
              <Button v-if="editingSubmission" type="button" variant="ghost" :disabled="saving" @click="cancelEditing">Отмена</Button>
            </div>
          </form>
          <form v-if="decisions.length && !editingSubmission" class="space-y-2 border-t pt-4" @submit.prevent="decide">
            <Label for="review-decision">Решение эксперта</Label>
            <select id="review-decision" v-model="decision" required class="h-9 w-full rounded-md border bg-background px-2 text-sm"><option value="" disabled>Выберите решение</option><option v-for="choice in decisions" :key="choice" :value="choice">{{ decisionLabels[choice] }}</option></select>
            <p v-if="selected.status === 'SUBMITTED' && !selected.submittedCommitSha && !pull?.merged" class="text-xs text-muted-foreground">Старая отправка привязана к PR. Студент может отправить новую версию кода без PR.</p>
            <Label for="review-comment">Комментарий {{ decision && decision !== 'ACCEPT' ? '(обязательный)' : '' }}</Label><Textarea id="review-comment" v-model="comment" maxlength="2000" rows="3" :required="!!decision && decision !== 'ACCEPT'" />
            <Button type="submit" :disabled="saving || !canDecide">Сохранить решение</Button>
          </form>
          <div class="space-y-3 border-t pt-4">
            <Button type="button" variant="ghost" size="sm" class="-ml-3" :aria-expanded="historyExpanded" @click="historyExpanded = !historyExpanded">{{ historyExpanded ? 'Скрыть историю' : 'История требования' }}</Button>
            <template v-if="historyExpanded">
            <p v-if="historyError" class="text-sm text-destructive">{{ historyError.message }}</p><p v-else-if="historyLoading && !history" class="text-sm text-muted-foreground">Загрузка…</p><p v-else-if="!history?.content.length" class="text-sm text-muted-foreground">История пуста.</p>
            <div v-for="action in history?.content ?? []" :key="action.id" class="space-y-1 border-l-2 border-border pl-3 py-1 text-sm"><p class="font-medium">{{ actionLabels[action.action] ?? action.action }}</p><p class="text-xs text-muted-foreground">{{ date(action.createdAt) }}</p><RouterLink v-if="action.submittedCommitSha && selected && hasPermission('READ_REPOSITORY')" :to="{ path: `/projects/${projectId}`, query: { repository: selected.repositoryId, tab: 'commits', commit: action.submittedCommitSha } }" class="block break-all text-xs text-primary hover:underline">{{ action.submittedBranch }} · {{ action.submittedCommitSha.slice(0, 12) }}</RouterLink><p v-else-if="action.submittedCommitSha" class="break-all text-xs">{{ action.submittedCommitSha.slice(0, 12) }}</p><p v-else-if="action.pullRequestNumber !== null" class="text-xs">PR #{{ action.pullRequestNumber }}</p><p v-if="action.comment" class="whitespace-pre-wrap break-words">{{ action.comment }}</p></div>
            <div v-if="historyPage > 0 || (history?.page.totalPages ?? 0) > 1" class="flex items-center justify-between gap-2 text-sm"><Button variant="outline" size="sm" :disabled="historyPage === 0 || historyLoading" @click="historyPage--">Назад</Button><span>{{ historyPage + 1 }} / {{ Math.max(1, history?.page.totalPages ?? 1) }}</span><Button variant="outline" size="sm" :disabled="!history || historyPage + 1 >= history.page.totalPages || historyLoading" @click="historyPage++">Далее</Button></div>
            </template>
          </div>
        </template>
      </CardContent>
    </Card>
  </section>
</template>
