import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { useQuery } from '@tanstack/vue-query'
import { notificationApi } from './api'

export function useUnreadCount(accountKey: MaybeRefOrGetter<string | undefined>) {
  const key = computed(() => toValue(accountKey))
  return useQuery({
    queryKey: computed(() => ['notifications', key.value, 'unread-count']),
    queryFn: notificationApi.getUnreadCount,
    enabled: computed(() => Boolean(key.value)),
    refetchInterval: 15000,
    refetchOnWindowFocus: true,
  })
}
