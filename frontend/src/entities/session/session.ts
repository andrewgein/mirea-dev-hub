import { useQuery } from '@tanstack/vue-query'
import type { MaybeRef } from 'vue'
import { accountApi } from '../account/api'

export function useSession(enabled: MaybeRef<boolean> = true) {
  return useQuery({
    queryKey: ['session'],
    queryFn: () => accountApi.getMe(),
    enabled,
    retry: false,
  })
}
