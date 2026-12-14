<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { Check } from 'lucide-vue-next'
import { useSession } from '@/entities/session/session'
import { notificationApi } from '@/entities/notification/api'
import { useUnreadCount } from '@/entities/notification/notification'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Skeleton } from '@/components/ui/skeleton'

const client = useQueryClient()
const { data: session, isError: sessionError } = useSession()
const accountKey = computed(() => session.value?.username)
const unreadOnly = ref(false)
const page = ref(0)
const size = 20
const busy = ref<string | null>(null)
const actionError = ref('')
const { data: countData, isError: countError } = useUnreadCount(accountKey)
const { data, error, isPending, isFetching, refetch } = useQuery({
  queryKey: computed(() => ['notifications', accountKey.value, 'list', unreadOnly.value, page.value]),
  queryFn: () => notificationApi.getAll(unreadOnly.value, page.value, size),
  enabled: computed(() => Boolean(accountKey.value)),
  refetchInterval: 15000,
})

watch([accountKey, unreadOnly], () => {
  page.value = 0
  actionError.value = ''
}, { flush: 'sync' })
watch(data, (result) => {
  if (result && page.value >= result.page.totalPages && page.value > 0) {
    page.value = Math.max(0, result.page.totalPages - 1)
  }
})

async function markRead(id?: string) {
  if (busy.value !== null || !accountKey.value) return
  const key = accountKey.value
  busy.value = id ?? 'all'
  actionError.value = ''
  try {
    if (id) await notificationApi.markAsRead(id)
    else await notificationApi.markAllAsRead()
    await client.invalidateQueries({ queryKey: ['notifications', key] })
  } catch (err) {
    if (accountKey.value === key) {
      actionError.value = err instanceof Error ? err.message : 'Не удалось обновить уведомления'
    }
  } finally {
    busy.value = null
  }
}

function formatDate(value: string) {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('ru-RU', {
    dateStyle: 'medium', timeStyle: 'short',
  })
}
</script>

<template>
  <section class="mx-auto max-w-4xl space-y-4">
    <h1 class="text-2xl font-semibold tracking-tight">Уведомления</h1>

    <div class="flex flex-wrap items-center justify-between gap-3 border-b border-border pb-3 text-sm">
      <label class="inline-flex cursor-pointer items-center gap-2 text-muted-foreground">
        <input v-model="unreadOnly" type="checkbox" class="size-4 accent-primary" />
        Только непрочитанные
      </label>
      <Button
        v-if="(countData && !countError && countData.count > 0) || data?.content.some(item => item.readAt === null)"
        variant="ghost" size="sm" class="h-auto px-2 py-1 text-muted-foreground"
        :disabled="!accountKey || busy !== null"
        @click="markRead()"
      >Отметить все прочитанными</Button>
    </div>

    <Alert v-if="actionError" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ actionError }}</AlertDescription></Alert>
    <Alert v-if="sessionError" variant="destructive"><AlertDescription>Не удалось загрузить текущий аккаунт.</AlertDescription></Alert>
    <Alert v-else-if="error" variant="destructive">
      <AlertTitle>Не удалось загрузить уведомления</AlertTitle>
      <AlertDescription>{{ error.message }}</AlertDescription>
      <Button size="sm" variant="outline" class="mt-2" @click="refetch()">Повторить</Button>
    </Alert>
    <div v-else-if="isPending" class="space-y-3" aria-label="Загрузка уведомлений">
      <Skeleton v-for="n in 3" :key="n" class="h-12 w-full" />
    </div>
    <p v-else-if="!data?.content.length" class="py-6 text-sm text-muted-foreground">
      {{ unreadOnly ? 'Нет непрочитанных уведомлений.' : 'Уведомлений пока нет.' }}
    </p>
    <ul v-else class="divide-y divide-border" aria-label="Список уведомлений">
      <li v-for="item in data.content" :key="item.id" class="flex items-start gap-3 py-3">
        <span class="mt-1.5 size-2 shrink-0 rounded-full" :class="item.readAt === null ? 'bg-primary' : 'bg-transparent'" aria-hidden="true" />
        <div class="min-w-0 flex-1 space-y-1">
          <p class="whitespace-pre-wrap break-words text-sm" :class="{ 'font-medium': item.readAt === null }">{{ item.text }}</p>
          <p class="text-xs text-muted-foreground">{{ formatDate(item.occurredAt) }}</p>
        </div>
        <Button v-if="item.readAt === null" variant="ghost" size="icon" class="size-8 shrink-0" :disabled="busy !== null" aria-label="Отметить прочитанным" title="Отметить прочитанным" @click="markRead(item.id)"><Check class="size-4" /></Button>
      </li>
    </ul>
    <div v-if="data && data.page.totalPages > 1" class="flex items-center justify-between gap-2 border-t pt-3">
      <Button size="sm" variant="outline" :disabled="page === 0 || busy !== null || isFetching" @click="page--">Назад</Button>
      <span class="text-sm text-muted-foreground">{{ page + 1 }} / {{ data.page.totalPages }}</span>
      <Button size="sm" variant="outline" :disabled="page + 1 >= data.page.totalPages || busy !== null || isFetching" @click="page++">Далее</Button>
    </div>
  </section>
</template>
