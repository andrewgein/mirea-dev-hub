import { api } from '@/shared/api/client'
import type { CreateTransferRequest, ProjectTransfer, TransferDecisionRequest, TransferPage } from './types'

export const transferApi = {
  getAll(page = 0, size = 20) {
    return api<TransferPage>(`/transfers?page=${page}&size=${size}`)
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
