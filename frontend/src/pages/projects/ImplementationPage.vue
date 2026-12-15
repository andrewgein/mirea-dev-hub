<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ProfileDisplayName from '@/entities/profile/ProfileDisplayName.vue'
import ReviewDialog from './ReviewDialog.vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoles } from '@/entities/session/roles'
import { useProject } from '@/entities/project/project'
import { usePermissions } from '@/entities/access/access'
import { canReadReview } from '@/entities/access/policy'
import { implementationApi } from '@/entities/implementation/api'
import { reviewApi } from '@/entities/review/api'
import { useImplementation } from '@/entities/implementation/implementation'
import { allowedTransitions, implementationStatusLabels as labels, requiresComment, type ImplementationStatus } from '@/entities/implementation/types'
import { ApiError } from '@/shared/api/client'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const props = defineProps<{ historyOnly?: boolean }>()
const route = useRoute()
const id = computed(() => String(route.params.id))
const cache = useQueryClient()
const { isReviewer: reviewer } = useRoles()
const { data: project } = useProject(id)
const { hasPermission, isPending: permissionsPending, error: permissionsError } = usePermissions(id)
const { data: current, isPending, error: loadError, refetch } = useImplementation(id)
const canViewHistory = computed(() => canReadReview(hasPermission, reviewer.value))
const available = computed(() => Boolean(project.value && (project.value.visibility === 'UNIVERSITY' || project.value.visibility === 'RESTRICTED') && project.value.status !== 'ARCHIVED'))
const targets = computed(() => {
  if (!current.value || loadError.value || !available.value || permissionsError.value || !hasPermission('READ_PROJECT')) return []
  const options = allowedTransitions[current.value.status]
  return options.filter(status => reviewer.value || (status === 'UNDER_REVIEW' && hasPermission('EDIT_PROJECT')))
})

const historyExpanded = ref(false)
const showDecision = ref(false)
const page = ref(0)
const { data: history, isFetching: historyLoading, error: historyError, refetch: refetchHistory } = useQuery({
  queryKey: computed(() => ['implementation-history', id.value, page.value]),
  queryFn: () => implementationApi.getHistory(id.value, page.value),
  enabled: computed(() => !!props.historyOnly && historyExpanded.value && canViewHistory.value),
  retry: false,
})
const { data: progress } = useQuery({
  queryKey: computed(() => ['requirement-progress', id.value]),
  queryFn: () => reviewApi.getRequirementProgress(id.value),
  enabled: computed(() => !props.historyOnly && reviewer.value && canViewHistory.value && !!current.value && current.value.status !== 'NOT_REVIEWED'),
  retry: false, refetchInterval: 10000,
})
const target = ref<ImplementationStatus | ''>('')
const comment = ref('')
const saving = ref(false)
const error = ref('')
const success = ref('')
const stageStep = computed(() => {
  switch (current.value?.status) {
    case 'READY_FOR_PILOT': case 'PILOT_IMPLEMENTATION': return 2
    case 'IMPLEMENTED': return 3
    case 'UNDER_REVIEW': case 'CHANGES_REQUIRED': case 'REJECTED': return 1
    default: return 0
  }
})
const stages = ['Рассмотрение', 'Пилотирование', 'Внедрение']
const actionLabels: Partial<Record<ImplementationStatus, string>> = {
  UNDER_REVIEW: 'Отправить на рассмотрение', CHANGES_REQUIRED: 'Вернуть на доработку',
  READY_FOR_PILOT: 'Одобрить пилотирование', PILOT_IMPLEMENTATION: 'Начать пилотирование',
  IMPLEMENTED: 'Подтвердить внедрение', REJECTED: 'Не одобрить проект',
}
const commentRequired = computed(() => requiresComment(target.value))
const forwardTarget = computed(() => ['READY_FOR_PILOT', 'PILOT_IMPLEMENTATION', 'IMPLEMENTED'].includes(target.value))
const blocked = computed(() => forwardTarget.value && (progress.value?.pending ?? 0) > 0)
const canSubmit = computed(() => !blocked.value && target.value !== '' && targets.value.includes(target.value) && (!commentRequired.value || !!comment.value.trim()) && comment.value.length <= 2000)

watch([id, () => current.value?.version, () => current.value?.status], () => {
  showDecision.value = false
  target.value = ''
  comment.value = ''
})
watch(id, () => { page.value = 0; error.value = ''; success.value = '' })

function startDecision() {
  target.value = targets.value.length === 1 ? targets.value[0]! : ''
  comment.value = ''; error.value = ''; success.value = ''; showDecision.value = true
}
async function submitReview() {
  target.value = 'UNDER_REVIEW'; comment.value = ''
  await submit()
}
async function submit() {
  const snapshot = current.value
  const status = target.value
  if (!snapshot || !status || !canSubmit.value || saving.value) return
  const projectId = id.value
  if (!reviewer.value && !window.confirm('Отправить проект на рассмотрение?')) return
  saving.value = true
  error.value = ''
  success.value = ''
  try {
    const result = await implementationApi.transition(projectId, {
      status,
      comment: comment.value.trim() || null,
      expectedVersion: snapshot.version,
    })
    cache.setQueryData(['implementation', projectId], result)
    if (id.value === projectId) {
      page.value = 0
      target.value = ''
      comment.value = ''
      showDecision.value = false
      success.value = status === 'UNDER_REVIEW' ? 'Проект отправлен на рассмотрение.' : 'Стадия внедрения обновлена.'
    }
    await cache.invalidateQueries({ queryKey: ['implementation-history', projectId] })
    await cache.invalidateQueries({ queryKey: ['implementation', projectId] })
  } catch (err) {
    if (id.value === projectId) {
      error.value = err instanceof Error ? err.message : 'Не удалось изменить стадию внедрения.'
      if (err instanceof ApiError && err.status === 409) {
        await refetch()
        await cache.invalidateQueries({ queryKey: ['implementation-history', projectId] })
      }
    }
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <section class="min-w-0 space-y-6">
    <Card v-if="!historyOnly">
      <CardContent class="space-y-4">
        <p v-if="isPending" class="text-sm text-muted-foreground">Загрузка…</p>
        <Alert v-else-if="loadError" variant="destructive"><AlertTitle>Не удалось загрузить стадию</AlertTitle><AlertDescription>{{ loadError.message }} <Button variant="outline" size="sm" @click="refetch()">Повторить</Button></AlertDescription></Alert>
        <template v-else-if="current">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="space-y-1">
              <p class="text-sm text-muted-foreground">Стадия внедрения</p>
              <h2 class="text-xl font-semibold">{{ labels[current.status] }}</h2>
            </div>
            <Button v-if="reviewer && targets.length" :disabled="saving" @click="startDecision">{{ targets.length === 1 ? actionLabels[targets[0]!] : 'Принять решение' }}</Button>
            <Button v-else-if="!reviewer && targets.includes('UNDER_REVIEW')" :disabled="saving" @click="submitReview">{{ current.status === 'NOT_REVIEWED' ? 'Отправить на рассмотрение' : 'Повторно отправить на рассмотрение' }}</Button>
          </div>
          <div v-if="current.status !== 'NOT_REVIEWED'" class="grid grid-cols-3 gap-2">
            <div v-for="(stage, index) in stages" :key="stage" class="min-w-0 space-y-1">
              <div class="h-1 rounded-full" :class="index < stageStep ? 'bg-primary' : 'bg-muted'" />
              <p class="text-xs" :class="index < stageStep ? 'text-foreground' : 'text-muted-foreground'">{{ stage }}</p>
            </div>
          </div>
          <p v-if="current.status === 'NOT_REVIEWED'" class="text-sm text-muted-foreground">Проект ещё не был отправлен на рассмотрение.</p>
          <p v-else-if="current.status === 'UNDER_REVIEW' && !reviewer" class="text-sm text-muted-foreground">Проект ожидает решения экспертов.</p>
          <p v-if="project && !available" class="text-sm text-muted-foreground">Изменение стадии доступно только неархивированным открытым и ограниченным проектам.</p>
          <p v-else-if="current.status === 'IMPLEMENTED'" class="text-sm text-muted-foreground">Внедрение завершено.</p>
          <p v-else-if="permissionsPending" class="text-sm text-muted-foreground">Проверка прав доступа…</p>
          <p v-else-if="permissionsError" class="text-sm text-muted-foreground">Не удалось проверить разрешения.</p>
          <ReviewDialog v-model="showDecision" title="Решение по внедрению" :busy="saving">
          <form v-if="reviewer && targets.length" class="space-y-4" @submit.prevent="submit">
            <div class="space-y-2">
              <Label for="implementation-status">Следующая стадия</Label>
              <select id="implementation-status" v-model="target" required :disabled="saving" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm">
                <option value="" disabled>Выберите стадию</option>
                <option v-for="status in targets" :key="status" :value="status">{{ actionLabels[status] ?? labels[status] }}</option>
              </select>
            </div>
            <div class="space-y-2">
              <Label for="implementation-comment">Комментарий {{ commentRequired ? '(обязательный)' : '(необязательный)' }}</Label>
              <Textarea id="implementation-comment" v-model="comment" :required="commentRequired" :disabled="saving" maxlength="2000" rows="4" placeholder="Причина перехода или рекомендации" />
              <p class="text-right text-xs text-muted-foreground">{{ comment.length }} / 2000</p>
            </div>
            <p v-if="blocked" class="text-sm text-destructive">Не закрыто обязательных требований: {{ progress?.pending }}. Сначала завершите их проверку.</p>
            <p v-else-if="forwardTarget" class="text-xs text-muted-foreground">Для перехода необходимо выполнить все обязательные требования.</p>
            <Alert v-if="error" variant="destructive"><AlertDescription>{{ error }}</AlertDescription></Alert>
            <Button type="submit" :disabled="saving || !canSubmit">{{ saving ? 'Сохранение…' : 'Подтвердить' }}</Button>
          </form>
          </ReviewDialog>
        </template>
        <Alert v-if="error" variant="destructive"><AlertTitle>Переход не выполнен</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
        <Alert v-if="success"><AlertTitle>{{ success }}</AlertTitle></Alert>
      </CardContent>
    </Card>
    <Card v-if="historyOnly && canViewHistory">
      <CardHeader>
        <button type="button" class="flex w-full items-center justify-between gap-2 text-left" :aria-expanded="historyExpanded" @click="historyExpanded = !historyExpanded">
          <CardTitle>История рассмотрения</CardTitle><span aria-hidden="true">{{ historyExpanded ? '⌃' : '⌄' }}</span>
        </button>
      </CardHeader>
      <CardContent v-if="historyExpanded" class="space-y-4">
        <p v-if="permissionsPending" class="text-sm text-muted-foreground">Проверка прав доступа…</p>
        <p v-else-if="!canViewHistory" class="text-sm text-muted-foreground">История доступна участникам проекта, экспертам и администраторам с правом просмотра проекта.</p>
        <template v-else>
          <p v-if="historyLoading" class="text-sm text-muted-foreground">Загрузка истории…</p>
          <Alert v-else-if="historyError" variant="destructive"><AlertTitle>Не удалось загрузить историю</AlertTitle><AlertDescription>{{ historyError.message }} <Button variant="outline" size="sm" @click="refetchHistory()">Повторить</Button></AlertDescription></Alert>
          <template v-else-if="history">
            <p v-if="!history.content.length" class="text-sm text-muted-foreground">Переходов пока нет.</p>
            <div v-for="item in history.content" :key="item.id" class="space-y-2 border-b border-border py-3">
              <div class="flex flex-wrap items-center gap-2 text-sm"><Badge variant="outline">{{ labels[item.previousStatus] }}</Badge><span aria-hidden="true">→</span><Badge variant="secondary">{{ labels[item.newStatus] }}</Badge></div>
              <p v-if="item.comment" class="whitespace-pre-wrap break-words text-sm">{{ item.comment }}</p>
              <p class="text-xs text-muted-foreground">{{ new Date(item.createdAt).toLocaleString('ru-RU') }} · версия {{ item.version }}</p>
              <p class="break-words text-xs text-muted-foreground">Автор: <ProfileDisplayName :user-id="item.changedBy" /></p>
            </div>
          </template>
          <div v-if="page > 0 || (history?.page.totalPages ?? 0) > 1" class="flex flex-wrap items-center justify-between gap-2 border-t pt-3 text-sm">
            <Button size="sm" variant="outline" :disabled="page === 0 || historyLoading" @click="page--">Назад</Button>
            <span>Страница {{ page + 1 }}<template v-if="history"> из {{ Math.max(1, history.page.totalPages) }}</template></span>
            <Button size="sm" variant="outline" :disabled="historyLoading || !history || page + 1 >= history.page.totalPages" @click="page++">Далее</Button>
          </div>
        </template>
      </CardContent>
    </Card>
  </section>
</template>
