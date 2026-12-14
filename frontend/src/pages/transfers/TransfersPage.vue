<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { transferApi } from '@/entities/transfer/api'
import { transferStatusLabels, transferStepLabels } from '@/entities/transfer/types'
import type { ProjectTransfer, TransferDecision } from '@/entities/transfer/types'
import { projectApi } from '@/entities/project/api'
import { useSession } from '@/entities/session/session'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'

const route = useRoute()
const queryClient = useQueryClient()
const { data: session } = useSession()
const isAdmin = computed(() => session.value?.roles?.includes('ADMIN') ?? false)
const isStudent = computed(() => session.value?.roles?.includes('STUDENT') ?? false)
const page = ref(0)
const selectedId = ref('')
const projectIdInput = ref('')
const projectId = ref('')
const motivation = ref('')
const comment = ref('')
const saving = ref(false)
const actionError = ref('')
const message = ref('')
const uuidPattern = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i

watch(() => route.query.projectId, value => {
  const id = typeof value === 'string' ? value : ''
  projectIdInput.value = id
  projectId.value = uuidPattern.test(id) ? id : ''
  motivation.value = ''
}, { immediate: true })

const { data: list, isPending: listPending, error: listError, refetch: refreshList } = useQuery({
  queryKey: computed(() => ['transfers', page.value]),
  queryFn: () => transferApi.getAll(page.value),
  refetchInterval: 10000,
})
const { data: selected, isFetching: detailFetching, error: detailError, refetch: refreshDetail } = useQuery({
  queryKey: computed(() => ['transfer', selectedId.value]),
  queryFn: () => transferApi.getById(selectedId.value),
  enabled: computed(() => Boolean(selectedId.value)),
  refetchInterval: 5000,
})
const { data: project, error: projectError, isFetching: projectFetching } = useQuery({
  queryKey: computed(() => ['project', projectId.value]),
  queryFn: () => projectApi.getById(projectId.value),
  enabled: computed(() => isStudent.value && Boolean(projectId.value)),
  retry: false,
})
const eligible = computed(() => Boolean(isStudent.value && project.value &&
  project.value.id === projectId.value && project.value.ownerId !== session.value?.id &&
  project.value.status === 'SUSPENDED' && project.value.visibility === 'UNIVERSITY'))
const canDecide = computed(() => selected.value?.status === 'PENDING' && Boolean(isAdmin.value || selected.value.previousOwnerId === session.value?.id))
const canCancel = computed(() => selected.value?.status === 'PENDING' && selected.value.requesterId === session.value?.id)
const date = (value: string) => new Date(value).toLocaleString('ru-RU')

function findProject() {
  actionError.value = ''
  const id = projectIdInput.value.trim()
  if (!uuidPattern.test(id)) { actionError.value = 'Введите корректный UUID проекта.'; return }
  projectId.value = id
}
function selectTransfer(id: string) {
  selectedId.value = id
  comment.value = ''
  actionError.value = ''
  message.value = ''
}
function errorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Операция не выполнена'
}
async function refreshAfterChange(value: ProjectTransfer) {
  queryClient.setQueryData(['transfer', value.id], value)
  await Promise.all([
    queryClient.invalidateQueries({ queryKey: ['transfers'] }),
    queryClient.invalidateQueries({ queryKey: ['transfer', value.id] }),
    queryClient.invalidateQueries({ queryKey: ['project', value.projectId] }),
    queryClient.invalidateQueries({ queryKey: ['projects'] }),
  ])
}
async function createTransfer() {
  if (!eligible.value || saving.value || !motivation.value.trim()) return
  saving.value = true
  actionError.value = ''
  message.value = ''
  try {
    const value = await transferApi.create({ projectId: projectId.value, motivation: motivation.value.trim() })
    page.value = 0
    selectTransfer(value.id)
    motivation.value = ''
    message.value = 'Заявка отправлена.'
    await refreshAfterChange(value)
  } catch (error) { actionError.value = errorMessage(error) }
  finally { saving.value = false }
}
async function decide(decision: TransferDecision) {
  const current = selected.value
  if (!current || saving.value || current.status !== 'PENDING') return
  if (decision === 'CANCEL' ? !canCancel.value : !canDecide.value) return
  if (decision === 'REJECT' && !comment.value.trim()) { actionError.value = 'Укажите причину отказа.'; return }
  const question = decision === 'APPROVE' ? 'Одобрить передачу проекта и его репозиториев заявителю?' : decision === 'REJECT' ? 'Отклонить заявку?' : 'Отменить свою заявку?'
  if (!window.confirm(question)) return
  saving.value = true
  actionError.value = ''
  message.value = ''
  try {
    const value = await transferApi.decide(current.id, { decision, comment: comment.value.trim() || null })
    comment.value = ''
    message.value = 'Решение сохранено.'
    await refreshAfterChange(value)
  } catch (error) { actionError.value = errorMessage(error) }
  finally { saving.value = false }
}
</script>

<template>
  <section class="space-y-6">
    <div><h1 class="text-2xl font-semibold tracking-tight">Передача проектов</h1><p class="mt-2 text-sm text-muted-foreground">Заявки на продолжение студенческих разработок</p></div>
    <Alert v-if="actionError" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ actionError }}</AlertDescription></Alert>
    <Alert v-if="message"><AlertDescription>{{ message }}</AlertDescription></Alert>
    <Card v-if="isStudent">
      <CardHeader><CardTitle>Новая заявка</CardTitle><CardDescription>Доступны чужие приостановленные проекты, видимые университету.</CardDescription></CardHeader>
      <CardContent class="space-y-4">
        <form class="space-y-2" @submit.prevent="findProject">
          <Label for="transfer-project-id">UUID проекта</Label>
          <div class="flex gap-2"><Input id="transfer-project-id" v-model="projectIdInput" required :disabled="saving" /><Button type="submit" variant="outline" :disabled="saving">Найти</Button></div>
        </form>
        <p v-if="projectFetching" class="text-sm text-muted-foreground">Загрузка проекта…</p>
        <p v-else-if="projectError" class="text-sm text-destructive">{{ projectError.message }}</p>
        <template v-else-if="project">
          <RouterLink :to="`/projects/${project.id}`" class="font-medium hover:underline">{{ project.name }}</RouterLink>
          <form v-if="eligible" class="space-y-3" @submit.prevent="createTransfer">
            <Label for="transfer-motivation">Почему вы хотите продолжить проект?</Label>
            <Textarea id="transfer-motivation" v-model="motivation" required maxlength="5000" rows="4" :disabled="saving" />
            <Button type="submit" :disabled="saving || !motivation.trim()">Отправить заявку</Button>
          </form>
          <p v-else class="text-sm text-muted-foreground">Этот проект не подходит для передачи.</p>
        </template>
      </CardContent>
    </Card>
    <div class="grid items-start gap-6 lg:grid-cols-2">
      <Card>
        <CardHeader><CardTitle>{{ isAdmin ? 'Все заявки' : 'Мои заявки и входящие запросы' }}</CardTitle></CardHeader>
        <CardContent class="space-y-3">
          <Button variant="outline" size="sm" @click="refreshList()">Обновить</Button>
          <p v-if="listPending" class="text-sm text-muted-foreground">Загрузка…</p>
          <Alert v-else-if="listError" variant="destructive"><AlertDescription>{{ listError.message }}</AlertDescription></Alert>
          <p v-else-if="!list?.content.length" class="text-sm text-muted-foreground">Заявок нет.</p>
          <button v-for="item in list?.content ?? []" :key="item.id" type="button" class="block w-full space-y-2 rounded-md border p-3 text-left hover:bg-muted/50" :class="{ 'border-primary': selectedId === item.id }" :disabled="saving" @click="selectTransfer(item.id)">
            <div class="flex flex-wrap items-center justify-between gap-2"><Badge variant="secondary">{{ transferStatusLabels[item.status] }}</Badge><span class="text-xs text-muted-foreground">{{ date(item.createdAt) }}</span></div>
            <p class="line-clamp-2 whitespace-pre-wrap text-sm">{{ item.motivation }}</p><p class="break-all font-mono text-xs text-muted-foreground">{{ item.projectId }}</p>
          </button>
          <div v-if="list" class="flex items-center justify-between gap-2 pt-2"><Button variant="outline" size="sm" :disabled="page === 0 || saving" @click="page--">Назад</Button><span class="text-xs text-muted-foreground">{{ list.page.totalPages ? page + 1 : 0 }} / {{ list.page.totalPages }}</span><Button variant="outline" size="sm" :disabled="page + 1 >= list.page.totalPages || saving" @click="page++">Далее</Button></div>
        </CardContent>
      </Card>
      <Card>
        <CardHeader><CardTitle>Информация о заявке</CardTitle></CardHeader>
        <CardContent class="space-y-4">
          <p v-if="!selectedId" class="text-sm text-muted-foreground">Выберите заявку из списка.</p>
          <Alert v-else-if="detailError" variant="destructive"><AlertDescription>{{ detailError.message }}</AlertDescription></Alert>
          <p v-else-if="!selected" class="text-sm text-muted-foreground">Загрузка…</p>
          <template v-else>
            <div class="flex items-center justify-between gap-2"><Badge variant="secondary">{{ transferStatusLabels[selected.status] }}</Badge><Button variant="outline" size="sm" :disabled="detailFetching || saving" @click="refreshDetail()">Обновить</Button></div>
            <div class="space-y-2 text-sm"><p>Проект: <RouterLink :to="`/projects/${selected.projectId}`" class="break-all text-primary hover:underline">{{ selected.projectId }}</RouterLink></p><p class="break-all">Заявитель: {{ selected.requesterId }}</p><p class="break-all">Предыдущий владелец: {{ selected.previousOwnerId }}</p><p>Создана: {{ date(selected.createdAt) }}</p><p>Обновлена: {{ date(selected.updatedAt) }}</p></div>
            <div class="space-y-1"><p class="text-sm font-medium">Мотивация</p><p class="whitespace-pre-wrap break-words text-sm">{{ selected.motivation }}</p></div>
            <div v-if="selected.step || selected.status === 'COMPLETED'" class="space-y-2 rounded-md border p-3 text-sm">
              <p v-if="selected.step">Этап: {{ transferStepLabels[selected.step] }}</p>
              <p>Репозитории: {{ selected.completedRepositories }} / {{ selected.totalRepositories }}</p>
              <progress v-if="selected.totalRepositories > 0" class="w-full" :value="selected.completedRepositories" :max="selected.totalRepositories" />
              <p v-if="selected.completedAt">Завершено: {{ date(selected.completedAt) }}</p>
            </div>
            <Alert v-if="selected.lastError" variant="destructive"><AlertTitle>Ошибка передачи</AlertTitle><AlertDescription>{{ selected.lastError }}</AlertDescription></Alert>
            <div v-if="selected.decidedBy" class="space-y-1 text-sm"><p class="break-all">Решение принято: {{ selected.decidedBy }}</p><p v-if="selected.decidedAt">{{ date(selected.decidedAt) }}</p><p v-if="selected.decisionComment" class="whitespace-pre-wrap break-words">{{ selected.decisionComment }}</p></div>
            <div v-if="canDecide || canCancel" class="space-y-3 border-t pt-4"><Label for="transfer-comment">Комментарий (обязателен при отказе)</Label><Textarea id="transfer-comment" v-model="comment" maxlength="2000" rows="3" :disabled="saving" /><div class="flex flex-wrap gap-2"><Button v-if="canDecide" :disabled="saving || detailFetching" @click="decide('APPROVE')">Одобрить</Button><Button v-if="canDecide" variant="destructive" :disabled="saving || detailFetching || !comment.trim()" @click="decide('REJECT')">Отклонить</Button><Button v-if="canCancel" variant="outline" :disabled="saving || detailFetching" @click="decide('CANCEL')">Отменить заявку</Button></div></div>
          </template>
        </CardContent>
      </Card>
    </div>
  </section>
</template>
