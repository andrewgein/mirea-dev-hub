<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import ProfileDisplayName from '@/entities/profile/ProfileDisplayName.vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useRoles } from '@/entities/session/roles'
import { useProject } from '@/entities/project/project'
import { usePermissions } from '@/entities/access/access'
import { canReadReview } from '@/entities/access/policy'
import { implementationApi } from '@/entities/implementation/api'
import { useImplementation } from '@/entities/implementation/implementation'
import { allowedTransitions, implementationStatusLabels as labels, requiresComment, type ImplementationStatus } from '@/entities/implementation/types'
import { ApiError } from '@/shared/api/client'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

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

const page = ref(0)
const { data: history, isFetching: historyLoading, error: historyError, refetch: refetchHistory } = useQuery({
  queryKey: computed(() => ['implementation-history', id.value, page.value]),
  queryFn: () => implementationApi.getHistory(id.value, page.value),
  enabled: canViewHistory,
  retry: false,
})
const target = ref<ImplementationStatus | ''>('')
const comment = ref('')
const saving = ref(false)
const error = ref('')
const success = ref('')
const commentRequired = computed(() => requiresComment(target.value))
const canSubmit = computed(() => target.value !== '' && targets.value.includes(target.value) && (!commentRequired.value || !!comment.value.trim()) && comment.value.length <= 2000)

watch([id, () => current.value?.version, () => current.value?.status], () => {
  target.value = ''
  comment.value = ''
})
watch(id, () => { page.value = 0; error.value = ''; success.value = '' })

async function submit() {
  const snapshot = current.value
  const status = target.value
  if (!snapshot || !status || !canSubmit.value || saving.value) return
  const projectId = id.value
  if (!window.confirm(`Изменить стадию внедрения на «${labels[status]}»?`)) return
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
      success.value = 'Стадия внедрения обновлена.'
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
    <Card>
      <CardHeader><CardTitle>Стадия внедрения</CardTitle></CardHeader>
      <CardContent class="space-y-4">
        <p v-if="isPending" class="text-sm text-muted-foreground">Загрузка…</p>
        <Alert v-else-if="loadError" variant="destructive"><AlertTitle>Не удалось загрузить стадию</AlertTitle><AlertDescription>{{ loadError.message }} <Button variant="outline" size="sm" @click="refetch()">Повторить</Button></AlertDescription></Alert>
        <template v-else-if="current">
          <Badge variant="secondary" class="whitespace-normal text-sm">{{ labels[current.status] }}</Badge>
          <p v-if="current.updatedAt" class="text-sm text-muted-foreground">Последнее изменение: {{ new Date(current.updatedAt).toLocaleString('ru-RU') }}</p>
          <p v-if="project && !available" class="text-sm text-muted-foreground">Изменение стадии доступно только неархивированным открытым и ограниченным проектам.</p>
          <p v-else-if="current.status === 'IMPLEMENTED'" class="text-sm text-muted-foreground">Внедрение завершено.</p>
          <p v-else-if="permissionsPending" class="text-sm text-muted-foreground">Проверка прав доступа…</p>
          <p v-else-if="permissionsError" class="text-sm text-muted-foreground">Не удалось проверить разрешения.</p>
          <form v-else-if="targets.length" class="space-y-4 border-t pt-4" @submit.prevent="submit">
            <div class="space-y-2">
              <Label for="implementation-status">Следующая стадия</Label>
              <select id="implementation-status" v-model="target" required :disabled="saving" class="h-9 w-full rounded-md border border-input bg-background px-3 text-sm">
                <option value="" disabled>Выберите стадию</option>
                <option v-for="status in targets" :key="status" :value="status">{{ labels[status] }}</option>
              </select>
            </div>
            <div class="space-y-2">
              <Label for="implementation-comment">Комментарий {{ commentRequired ? '(обязательный)' : '(необязательный)' }}</Label>
              <Textarea id="implementation-comment" v-model="comment" :required="commentRequired" :disabled="saving" maxlength="2000" rows="4" placeholder="Причина перехода или рекомендации" />
              <p class="text-right text-xs text-muted-foreground">{{ comment.length }} / 2000</p>
            </div>
            <p v-if="target === 'READY_FOR_PILOT' || target === 'PILOT_IMPLEMENTATION' || target === 'IMPLEMENTED'" class="text-xs text-muted-foreground">Для перехода необходимо выполнить все обязательные требования.</p>
            <Button type="submit" :disabled="saving || !canSubmit">{{ saving ? 'Сохранение…' : 'Изменить стадию' }}</Button>
          </form>
          <p v-else class="text-sm text-muted-foreground">Нет доступных переходов для текущего пользователя.</p>
        </template>
        <Alert v-if="error" variant="destructive"><AlertTitle>Переход не выполнен</AlertTitle><AlertDescription>{{ error }}</AlertDescription></Alert>
        <Alert v-if="success"><AlertTitle>{{ success }}</AlertTitle></Alert>
      </CardContent>
    </Card>
    <Card v-if="canViewHistory">
      <CardHeader><CardTitle>История внедрения</CardTitle></CardHeader>
      <CardContent class="space-y-4">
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
