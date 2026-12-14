import { useQuery } from '@tanstack/vue-query'
import { computed, toValue, type MaybeRefOrGetter } from 'vue'
import { implementationApi } from './api'

export function useImplementation(projectId: MaybeRefOrGetter<string>) {
  return useQuery({
    queryKey: computed(() => ['implementation', toValue(projectId)]),
    queryFn: () => implementationApi.getByProjectId(toValue(projectId)),
    enabled: computed(() => Boolean(toValue(projectId))),
    retry: false,
  })
}
