<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { Bell, Check, CheckCheck, RefreshCw } from 'lucide-vue-next'
import { useSession } from '@/entities/session/session'
import { notificationApi } from '@/entities/notification/api'
import { useUnreadCount } from '@/entities/notification/notification'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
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

async function refresh() {
  if (!accountKey.value) return
  await client.invalidateQueries({ queryKey: ['notifications', accountKey.value] })
}

function formatDate(value: string) {
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString('ru-RU', {
    dateStyle: 'medium', timeStyle: 'short',
  })
}
</script>

<template>
  <section class="mx-auto max-w-4xl space-y-6">
    <div class="flex flex-wrap items-start justify-between gap-4">
      <div>
        <h1 class="text-3xl font-semibold tracking-tight">Уведомления</h1>
        <p class="mt-2 text-muted-foreground">
          События проектов и изменения, которые вас касаются.
        </p>
      </div>
      <Button variant="outline" :disabled="!accountKey || busy !== null || isFetching" @click="refresh">
        <RefreshCw class="size-4" :class="{ 'animate-spin': isFetching }" /> Обновить
      </Button>
    </div>
    <Card>
      <CardHeader>
        <CardTitle class="flex items-center gap-2">
          <Bell class="size-5" /> Входящие
          <Badge v-if="countData && !countError" variant="secondary">{{ countData.count }} непрочитанных</Badge>
        </CardTitle>
        <CardDescription>Уведомления обновляются автоматически каждые 15 секунд.</CardDescription>
      </CardHeader>
      <CardContent class="space-y-4">
        <div class="flex flex-wrap items-center justify-between gap-2">
          <div class="flex gap-2">
            <Button size="sm" :variant="!unreadOnly ? 'default' : 'outline'" :aria-pressed="!unreadOnly" @click="unreadOnly = false">Все</Button>
            <Button size="sm" :variant="unreadOnly ? 'default' : 'outline'" :aria-pressed="unreadOnly" @click="unreadOnly = true">Непрочитанные</Button>
          </div>
          <Button size="sm" variant="outline" :disabled="!accountKey || busy !== null || (!countError && countData?.count === 0)" @click="markRead()">
            <CheckCheck class="size-4" /> Прочитать все
          </Button>
        </div>
        <Alert v-if="actionError" variant="destructive"><AlertTitle>Ошибка</AlertTitle><AlertDescription>{{ actionError }}</AlertDescription></Alert>
        <Alert v-if="sessionError" variant="destructive"><AlertDescription>Не удалось загрузить текущий аккаунт.</AlertDescription></Alert>
        <Alert v-else-if="error" variant="destructive">
          <AlertTitle>Не удалось загрузить уведомления</AlertTitle>
          <AlertDescription>{{ error.message }}</AlertDescription>
          <Button size="sm" variant="outline" class="mt-2" @click="refetch()">Повторить</Button>
        </Alert>
        <div v-else-if="isPending" class="space-y-3" aria-label="Загрузка уведомлений">
          <Skeleton v-for="n in 3" :key="n" class="h-20 w-full" />
        </div>
        <div v-else-if="!data?.content.length" class="py-10 text-center text-sm text-muted-foreground">
          {{ unreadOnly ? 'Нет непрочитанных уведомлений.' : 'Уведомлений пока нет.' }}
        </div>
        <template v-else>
          <article
            v-for="item in data.content" :key="item.id"
            class="flex items-start gap-3 rounded-lg border p-4"
            :class="{ 'border-primary/30 bg-primary/5': item.readAt === null }"
          >
            <div class="mt-1.5 size-2 shrink-0 rounded-full" :class="item.readAt === null ? 'bg-primary' : 'bg-muted-foreground/30'" />
            <div class="min-w-0 flex-1 space-y-2">
              <p class="whitespace-pre-wrap break-words text-sm" :class="{ 'font-medium': item.readAt === null }">{{ item.text }}</p>
              <p class="text-xs text-muted-foreground">{{ formatDate(item.occurredAt) }}</p>
            </div>
            <Button v-if="item.readAt === null" variant="ghost" size="icon" class="shrink-0" :disabled="busy !== null" aria-label="Отметить прочитанным" title="Отметить прочитанным" @click="markRead(item.id)"><Check class="size-4" /></Button>
          </article>
        </template>
        <div v-if="data && data.page.totalPages > 1" class="flex items-center justify-between gap-2 border-t pt-4">
          <Button size="sm" variant="outline" :disabled="page === 0 || busy !== null || isFetching" @click="page--">Назад</Button>
          <span class="text-sm text-muted-foreground">{{ page + 1 }} / {{ data.page.totalPages }}</span>
          <Button size="sm" variant="outline" :disabled="page + 1 >= data.page.totalPages || busy !== null || isFetching" @click="page++">Далее</Button>
        </div>
      </CardContent>
    </Card>
  </section>
</template>
