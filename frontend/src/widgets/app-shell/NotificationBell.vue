<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { Bell } from 'lucide-vue-next'
import { useUnreadCount } from '@/entities/notification/notification'

const props = defineProps<{ accountKey?: string }>()
const { data, isError } = useUnreadCount(() => props.accountKey)
const count = computed(() => (isError.value ? undefined : data.value?.count))
const label = computed(() =>
  count.value === undefined ? 'Уведомления' : `Уведомления: непрочитанных ${count.value}`,
)
</script>

<template>
  <RouterLink
    to="/notifications"
    :aria-label="label"
    :title="label"
    class="flex w-full items-center gap-2"
  >
    <Bell aria-hidden="true" />
    <span>Уведомления</span>
    <span
      v-if="count !== undefined && count > 0"
      class="ml-auto min-w-5 rounded-full bg-primary px-1 text-center text-[10px] font-semibold leading-5 text-primary-foreground"
      >{{ count > 99 ? '99+' : count }}</span
    >
  </RouterLink>
</template>
