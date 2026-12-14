import { useQuery } from '@tanstack/vue-query'
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { accessApi } from './api'
import type { ProjectPermission } from './types'

export function usePermissions(projectId: MaybeRefOrGetter<string>) {
  const query = useQuery({
    queryKey: computed(() => ['permissions', toValue(projectId)]),
    queryFn: () => accessApi.getPermissions(toValue(projectId)),
    enabled: computed(() => Boolean(toValue(projectId))),
    retry: false,
    refetchInterval: 15000,
  })
  function hasPermission(permission: ProjectPermission) {
    return !query.isError.value && (query.data.value?.includes(permission) ?? false)
  }
  return { ...query, hasPermission }
}
