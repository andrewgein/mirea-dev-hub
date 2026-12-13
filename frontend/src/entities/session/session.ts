import { useQuery } from '@tanstack/vue-query'
import { api } from '../../shared/api/client'

export interface Session {
  authenticated: boolean
  username?: string
  roles?: string[]
}

export function useSession() {
  return useQuery({
    queryKey: ['session'],
    queryFn: () => api<Session>('/auth/me'),
    retry: false,
  })
}
