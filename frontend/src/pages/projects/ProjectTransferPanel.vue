<script setup lang="ts">
import { computed, ref } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { useSession } from '@/entities/session/session'
import type { Project } from '@/entities/project/types'
import { transferApi } from '@/entities/transfer/api'
import { ApiError } from '@/shared/api/client'
import { Button } from '@/components/ui/button'
import { Textarea } from '@/components/ui/textarea'
import { Label } from '@/components/ui/label'
import TransferRequestDetails from './TransferRequestDetails.vue'

const props = defineProps<{ project: Project; mode: 'owner' | 'requester' }>()
const client = useQueryClient()
const { data: session } = useSession()
const owner = computed(() => !!session.value && props.project.ownerId === session.value.id)
const admin = computed(() => session.value?.roles.includes('ADMIN') ?? false)
const student = computed(() => session.value?.roles.includes('STUDENT') ?? false)
const visible = computed(() => props.mode === 'owner' ? owner.value || admin.value : student.value && !owner.value)
const eligible = computed(() => props.mode === 'requester' && visible.value && props.project.status === 'SUSPENDED' && props.project.visibility === 'UNIVERSITY')
const queryKey = computed(() => ['transfers', 'project', session.value?.id, props.project.id, props.mode])
const query = useQuery({
  queryKey,
  queryFn: () => transferApi.getByProject(props.project.id, props.mode === 'requester'),
  enabled: visible, retry: false, refetchInterval: 10000,
})
const { data, isPending, error: loadError } = query
const latest = computed(() => data.value?.content[0])
const active = computed(() => latest.value?.status === 'PENDING' || latest.value?.status === 'APPROVED')
const opened = ref(false)
const motivation = ref('')
const busy = ref(false)
const error = ref('')

async function submit() {
  if (!eligible.value || active.value || busy.value || !motivation.value.trim() || loadError.value || isPending.value) return
  const projectId = props.project.id
  const key = queryKey.value
  busy.value = true; error.value = ''
  try {
    const transfer = await transferApi.create({ projectId, motivation: motivation.value.trim() })
    client.setQueryData(key, { content: [transfer], page: { number: 0, size: 1, totalElements: 1, totalPages: 1 } })
    motivation.value = ''; opened.value = false
    await client.invalidateQueries({ queryKey: ['transfers'] })
  } catch (err) {
    error.value = err instanceof ApiError && err.status === 409
      ? 'Проект сейчас недоступен для передачи или на него уже подана активная заявка.'
      : err instanceof Error ? err.message : 'Не удалось отправить заявку.'
    await query.refetch()
  } finally { busy.value = false }
}
</script>

<template>
  <section v-if="visible && (mode === 'owner' || eligible || latest)" class="min-w-0 space-y-3" :class="mode === 'owner' ? 'border-t border-border pt-5' : ''">
    <h2 v-if="mode === 'owner'" class="text-lg font-semibold">Передача проекта</h2>
    <p v-if="isPending" class="text-sm text-muted-foreground">Загрузка заявки…</p>
    <div v-else-if="loadError" class="flex flex-wrap items-center gap-2 text-sm text-destructive" role="alert">
      Не удалось загрузить заявку.
      <Button size="sm" variant="ghost" @click="query.refetch()">Повторить</Button>
    </div>
    <template v-else>
      <TransferRequestDetails v-if="latest" :key="latest.id" :transfer="latest" />
      <p v-else-if="mode === 'owner'" class="text-sm text-muted-foreground">Нет заявок на передачу.</p>
      <template v-if="eligible && !active">
        <Button v-if="!opened" variant="outline" size="sm" @click="opened = true; error = ''">Продолжить разработку</Button>
        <form v-else class="max-w-2xl space-y-3 border-t pt-3" @submit.prevent="submit">
          <Label for="transfer-motivation">Почему вы хотите продолжить разработку?</Label>
          <Textarea id="transfer-motivation" v-model="motivation" required maxlength="5000" rows="4" :disabled="busy" />
          <p v-if="error" role="alert" class="text-sm text-destructive">{{ error }}</p>
          <div class="flex flex-wrap gap-2">
            <Button type="submit" size="sm" :disabled="busy || !motivation.trim()">{{ busy ? 'Отправка…' : 'Отправить заявку' }}</Button>
            <Button type="button" size="sm" variant="ghost" :disabled="busy" @click="opened = false; error = ''">Отмена</Button>
          </div>
        </form>
      </template>
    </template>
  </section>
</template>
