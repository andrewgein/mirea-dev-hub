<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { Bell } from 'lucide-vue-next'
import { Button } from '@/components/ui/button'
import { useUnreadCount } from '@/entities/notification/notification'

const props = defineProps<{ accountKey: string }>()
const { data, isError } = useUnreadCount(() => props.accountKey)
const count = computed(() => isError.value ? undefined : data.value?.count)
const label = computed(() => count.value === undefined
  ? 'Уведомления'
  : `Уведомления: непрочитанных ${count.value}`)
</script>

<template>
  <Button as-child variant="ghost" size="icon" class="relative shrink-0">
    <RouterLink to="/notifications" :aria-label="label" :title="label">
      <Bell class="size-5" aria-hidden="true" />
      <span
        v-if="count !== undefined && count > 0"
        class="absolute -right-1 -top-1 min-w-5 rounded-full bg-primary px-1 text-center text-[10px] font-semibold leading-5 text-primary-foreground"
      >{{ count > 99 ? '99+' : count }}</span>
    </RouterLink>
  </Button>
</template>
