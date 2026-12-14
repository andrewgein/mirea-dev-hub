import { api } from '@/shared/api/client'
import type { Implementation, TransitionPage, TransitionRequest } from './types'

const path = (projectId: string) => `/implementation/projects/${encodeURIComponent(projectId)}`

export const implementationApi = {
  getByProjectId(projectId: string) {
    return api<Implementation>(path(projectId))
  },
  getHistory(projectId: string, page = 0, size = 20) {
    return api<TransitionPage>(`${path(projectId)}/history?page=${page}&size=${size}`)
  },
  transition(projectId: string, request: TransitionRequest) {
    return api<Implementation>(`${path(projectId)}/transitions`, {
      method: 'POST',
      body: JSON.stringify(request),
    })
  },
}
