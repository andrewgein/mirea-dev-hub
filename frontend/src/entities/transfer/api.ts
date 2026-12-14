import { api } from '@/shared/api/client'
import type { CreateTransferRequest, ProjectTransfer, TransferDecisionRequest, TransferPage } from './types'

export const transferApi = {
  getAll(page = 0, size = 20) {
    return api<TransferPage>(`/transfers?page=${page}&size=${size}`)
  },
  getByProject(projectId: string, requesterOnly = false) {
    const params = new URLSearchParams({ projectId, requesterOnly: String(requesterOnly), page: '0', size: '1' })
    return api<TransferPage>(`/transfers?${params}`)
  },
  getById(id: string) {
    return api<ProjectTransfer>(`/transfers/${encodeURIComponent(id)}`)
  },
  create(request: CreateTransferRequest) {
    return api<ProjectTransfer>('/transfers', { method: 'POST', body: JSON.stringify(request) })
  },
  decide(id: string, request: TransferDecisionRequest) {
    return api<ProjectTransfer>(`/transfers/${encodeURIComponent(id)}/decisions`, {
      method: 'POST', body: JSON.stringify(request),
    })
  },
}
