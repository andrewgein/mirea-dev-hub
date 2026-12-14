<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useSession } from '@/entities/session/session'
import { profileApi } from '@/entities/profile/api'
import { projectApi } from '@/entities/project/api'
import { transferApi } from '@/entities/transfer/api'
import { transferStatusLabels, transferStepLabels, type ProjectTransfer, type TransferDecision } from '@/entities/transfer/types'
import { Button } from '@/components/ui/button'
import { Badge } from '@/components/ui/badge'
import { Textarea } from '@/components/ui/textarea'
import { Label } from '@/components/ui/label'

const props = defineProps<{ transfer: ProjectTransfer; showProject?: boolean }>()
const client = useQueryClient()
const { data: session } = useSession()
const { data: requester } = useQuery({
  queryKey: computed(() => ['transfer-requester', session.value?.id, props.transfer.requesterId]),
  queryFn: () => profileApi.getById(props.transfer.requesterId),
  enabled: computed(() => !!session.value?.id), retry: false, staleTime: 60_000,
})
const { data: project } = useQuery({
  queryKey: computed(() => ['transfer-project-name', session.value?.id, props.transfer.projectId]),
  queryFn: () => projectApi.getById(props.transfer.projectId),
  enabled: computed(() => !!props.showProject && !!session.value?.id), retry: false, staleTime: 60_000,
})
const requesterName = computed(() => {
  const p = requester.value
  return p ? [p.lastName, p.firstName, p.middleName].filter(Boolean).join(' ') || p.username : 'Заявитель'
})
const pending = computed(() => props.transfer.status === 'PENDING')
const canDecide = computed(() => pending.value && !!session.value && (session.value.roles.includes('ADMIN') || session.value.id === props.transfer.previousOwnerId))
const canCancel = computed(() => pending.value && session.value?.id === props.transfer.requesterId)
const comment = ref('')
const busy = ref(false)
const error = ref('')
const date = (value: string) => new Date(value).toLocaleString('ru-RU')

async function refresh(projectId: string) {
  await Promise.all([
    client.invalidateQueries({ queryKey: ['transfers'] }),
    client.invalidateQueries({ queryKey: ['project', projectId] }),
    client.invalidateQueries({ queryKey: ['projects'] }),
    client.invalidateQueries({ queryKey: ['permissions', projectId] }),
    client.invalidateQueries({ queryKey: ['repositories', projectId] }),
  ])
}
watch(() => props.transfer.status, (status, previous) => {
  if (status === 'COMPLETED' && previous !== status) void refresh(props.transfer.projectId)
})

async function decide(decision: TransferDecision) {
  if (busy.value || (decision === 'CANCEL' ? !canCancel.value : !canDecide.value)) return
  if (decision === 'REJECT' && !comment.value.trim()) return
  const question = decision === 'APPROVE' ? 'Передать проект и его репозиторий заявителю?' : decision === 'REJECT' ? 'Отклонить заявку?' : 'Отменить заявку?'
  if (!window.confirm(question)) return
  const item = props.transfer
  busy.value = true; error.value = ''
  try {
    await transferApi.decide(item.id, { decision, comment: decision === 'CANCEL' ? null : comment.value.trim() || null })
    comment.value = ''
    await refresh(item.projectId)
  } catch (err) {
    error.value = err instanceof Error ? err.message : 'Не удалось сохранить решение.'
    await client.invalidateQueries({ queryKey: ['transfers'] })
  } finally { busy.value = false }
}
</script>

<template>
  <div class="min-w-0 space-y-3 text-sm">
    <div v-if="showProject" class="font-medium">
      <RouterLink v-if="project" :to="`/projects/${transfer.projectId}`" class="text-primary hover:underline">{{ project.name }}</RouterLink>
      <span v-else>Проект</span>
    </div>
    <div class="flex flex-wrap items-center justify-between gap-2">
      <div>
        <p class="font-medium">{{ requesterName }}</p>
        <p v-if="requester && requesterName !== requester.username" class="text-xs text-muted-foreground">@{{ requester.username }}</p>
      </div>
      <Badge variant="secondary">{{ transferStatusLabels[transfer.status] }}</Badge>
    </div>
    <p class="whitespace-pre-wrap break-words">{{ transfer.motivation }}</p>
    <p class="text-xs text-muted-foreground">{{ date(transfer.createdAt) }}</p>
    <p v-if="transfer.decisionComment" class="whitespace-pre-wrap break-words text-muted-foreground">Комментарий: {{ transfer.decisionComment }}</p>
    <template v-if="transfer.status === 'APPROVED'">
      <p v-if="transfer.step" class="text-muted-foreground">{{ transferStepLabels[transfer.step] }}</p>
      <progress v-if="transfer.totalRepositories > 0" class="w-full" :value="transfer.completedRepositories" :max="transfer.totalRepositories" />
    </template>
    <p v-if="transfer.lastError && (transfer.status === 'APPROVED' || transfer.status === 'FAILED')" class="text-destructive">Не удалось завершить передачу. {{ transfer.status === 'APPROVED' ? 'Система повторит попытку.' : 'Обратитесь к администратору.' }}</p>
    <p v-if="error" role="alert" class="text-destructive">{{ error }}</p>
    <div v-if="canDecide" class="space-y-2 border-t pt-3">
      <Label :for="`transfer-comment-${transfer.id}`">Комментарий (обязателен при отказе)</Label>
      <Textarea :id="`transfer-comment-${transfer.id}`" v-model="comment" maxlength="2000" rows="3" :disabled="busy" />
      <div class="flex flex-wrap gap-2">
        <Button size="sm" :disabled="busy" @click="decide('APPROVE')">Одобрить</Button>
        <Button size="sm" variant="outline" :disabled="busy || !comment.trim()" @click="decide('REJECT')">Отклонить</Button>
      </div>
    </div>
    <Button v-if="canCancel" size="sm" variant="outline" :disabled="busy" @click="decide('CANCEL')">Отменить заявку</Button>
  </div>
</template>
