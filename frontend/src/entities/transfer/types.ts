export type TransferStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'CANCELLED' | 'COMPLETED' | 'FAILED'
export type TransferStep = 'LOCK_PROJECT' | 'PREPARE' | 'CHANGE_OWNER' | 'UPDATE_ACCESS' | 'TRANSFER_REPOSITORIES' | 'FINISH' | 'ABORT'
export type TransferDecision = 'APPROVE' | 'REJECT' | 'CANCEL'

export interface ProjectTransfer {
  id: string
  projectId: string
  requesterId: string
  previousOwnerId: string
  motivation: string
  status: TransferStatus
  step: TransferStep | null
  decidedBy: string | null
  decisionComment: string | null
  decidedAt: string | null
  completedAt: string | null
  totalRepositories: number
  completedRepositories: number
  lastError: string | null
  createdAt: string
  updatedAt: string
}

export interface TransferPage {
  content: ProjectTransfer[]
  page: { number: number; size: number; totalElements: number; totalPages: number }
}
export interface CreateTransferRequest { projectId: string; motivation: string }
export interface TransferDecisionRequest { decision: TransferDecision; comment?: string | null }

export const transferStatusLabels: Record<TransferStatus, string> = {
  PENDING: 'Ожидает решения', APPROVED: 'Передача выполняется', REJECTED: 'Отклонена',
  CANCELLED: 'Отменена', COMPLETED: 'Завершена', FAILED: 'Не выполнена',
}
export const transferStepLabels: Record<TransferStep, string> = {
  LOCK_PROJECT: 'Блокировка проекта', PREPARE: 'Подготовка', CHANGE_OWNER: 'Смена владельца',
  UPDATE_ACCESS: 'Обновление доступа', TRANSFER_REPOSITORIES: 'Передача репозиториев',
  FINISH: 'Завершение', ABORT: 'Отмена операции',
}
