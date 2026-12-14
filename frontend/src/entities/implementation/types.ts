export type ImplementationStatus =
  | 'NOT_REVIEWED'
  | 'UNDER_REVIEW'
  | 'CHANGES_REQUIRED'
  | 'READY_FOR_PILOT'
  | 'PILOT_IMPLEMENTATION'
  | 'IMPLEMENTED'
  | 'REJECTED'

export interface Implementation {
  projectId: string
  status: ImplementationStatus
  updatedAt: string | null
  version: number | null
}

export interface TransitionRequest {
  status: ImplementationStatus
  comment: string | null
  expectedVersion: number | null
}

export interface ImplementationTransition {
  id: string
  previousStatus: ImplementationStatus
  newStatus: ImplementationStatus
  changedBy: string
  comment: string | null
  version: number
  createdAt: string
}

export interface TransitionPage {
  content: ImplementationTransition[]
  page: { number: number; size: number; totalElements: number; totalPages: number }
}

export const implementationStatusLabels: Record<ImplementationStatus, string> = {
  NOT_REVIEWED: 'Не рассматривался',
  UNDER_REVIEW: 'На рассмотрении',
  CHANGES_REQUIRED: 'Требуется доработка',
  READY_FOR_PILOT: 'Готов к пилотированию',
  PILOT_IMPLEMENTATION: 'Пилотное внедрение',
  IMPLEMENTED: 'Внедрён',
  REJECTED: 'Не одобрен',
}

export const allowedTransitions: Record<ImplementationStatus, ImplementationStatus[]> = {
  NOT_REVIEWED: ['UNDER_REVIEW'],
  UNDER_REVIEW: ['CHANGES_REQUIRED', 'READY_FOR_PILOT', 'REJECTED'],
  CHANGES_REQUIRED: ['UNDER_REVIEW'],
  READY_FOR_PILOT: ['PILOT_IMPLEMENTATION', 'CHANGES_REQUIRED'],
  PILOT_IMPLEMENTATION: ['IMPLEMENTED', 'CHANGES_REQUIRED'],
  IMPLEMENTED: [],
  REJECTED: ['UNDER_REVIEW'],
}

export function requiresComment(status: ImplementationStatus | '') {
  return status === 'CHANGES_REQUIRED' || status === 'REJECTED'
}
