<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { useSession } from '@/entities/session/session'
import { transferApi } from '@/entities/transfer/api'
import { Button } from '@/components/ui/button'
import TransferRequestDetails from '../projects/TransferRequestDetails.vue'

const { data: session, isPending: sessionPending } = useSession()
const admin = computed(() => session.value?.roles.includes('ADMIN') ?? false)
const page = ref(0)
const { data, isPending, error, isFetching, refetch } = useQuery({
  queryKey: computed(() => ['transfers', 'admin', session.value?.id, page.value]),
  queryFn: () => transferApi.getAll(page.value),
  enabled: admin, retry: false, refetchInterval: 10000,
})
watch(() => session.value?.id, () => { page.value = 0 })
watch(data, result => {
  if (result && page.value > 0 && page.value >= result.page.totalPages) page.value = Math.max(0, result.page.totalPages - 1)
})
</script>

<template>
  <section class="mx-auto max-w-3xl space-y-5">
    <h1 class="text-2xl font-semibold tracking-tight">Заявки на передачу проектов</h1>
    <p v-if="sessionPending" class="text-sm text-muted-foreground">Загрузка…</p>
    <p v-else-if="!admin" class="text-sm text-muted-foreground">Раздел доступен администраторам. Управление заявками находится на странице соответствующего проекта.</p>
    <template v-else>
      <p v-if="isPending" class="text-sm text-muted-foreground">Загрузка…</p>
      <div v-else-if="error" role="alert" class="text-sm text-destructive">{{ error.message }} <Button variant="ghost" size="sm" @click="refetch()">Повторить</Button></div>
      <p v-else-if="!data?.content.length" class="text-sm text-muted-foreground">Заявок нет.</p>
      <div v-else class="divide-y border-y">
        <article v-for="item in data.content" :key="item.id" class="py-4">
          <TransferRequestDetails :transfer="item" show-project />
        </article>
      </div>
      <div v-if="data && data.page.totalPages > 1" class="flex items-center justify-between gap-2 text-sm">
        <Button variant="outline" size="sm" :disabled="page === 0 || isFetching" @click="page--">Назад</Button>
        <span>{{ page + 1 }} / {{ data.page.totalPages }}</span>
        <Button variant="outline" size="sm" :disabled="page + 1 >= data.page.totalPages || isFetching" @click="page++">Далее</Button>
      </div>
    </template>
  </section>
</template>
