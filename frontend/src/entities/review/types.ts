export type RequirementStatus = 'OPEN' | 'SUBMITTED' | 'ACCEPTED' | 'WAIVED'
export type RequirementDecision = 'ACCEPT' | 'RETURN' | 'WAIVE'
export type ReviewRecommendation = 'CHANGES_REQUIRED' | 'RECOMMEND_PILOT' | 'REJECT'

export interface RequirementProgress { completed: number; total: number; pending: number }

export interface Requirement {
  id: string
  projectId: string
  repositoryId: string
  authorId: string
  title: string
  description: string
  mandatory: boolean
  status: RequirementStatus
  issueNumber: number | null
  pullRequestNumber: number | null
  submittedCommitSha: string | null
  submittedBranch: string | null
  submissionComment: string | null
  submittedBy: string | null
  decisionBy: string | null
  decisionComment: string | null
  createdAt: string
  updatedAt: string
  version: number
}
export interface RequirementAction {
  id: string
  actorId: string
  action: string
  comment: string | null
  pullRequestNumber: number | null
  submittedCommitSha: string | null
  submittedBranch: string | null
  createdAt: string
}
export interface SubmittedPullRequest {
  number: number
  title: string
  state: string
  merged: boolean
  headRef: string
  baseRef: string
}
export interface Assessment {
  id: string
  projectId: string
  expertId: string
  recommendation: ReviewRecommendation
  comment: string
  createdAt: string
}
export interface CreateRequirementRequest {
  repositoryId: string
  title: string
  description: string
  mandatory: boolean
}
export interface SubmitRequirementRequest { branch: string; commitSha: string; comment: string | null; expectedVersion: number }
export interface RequirementDecisionRequest {
  decision: RequirementDecision
  comment: string | null
  expectedVersion: number
}
export interface CreateAssessmentRequest { recommendation: ReviewRecommendation; comment: string }
export interface ReviewPage<T> {
  content: T[]
  page: { number: number; size: number; totalElements: number; totalPages: number }
}
export const requirementStatusLabels: Record<RequirementStatus, string> = {
  OPEN: 'Открыто', SUBMITTED: 'На проверке', ACCEPTED: 'Принято', WAIVED: 'Снято',
}
export const decisionLabels: Record<RequirementDecision, string> = {
  ACCEPT: 'Принять', RETURN: 'Вернуть на доработку', WAIVE: 'Снять требование',
}
export const recommendationLabels: Record<ReviewRecommendation, string> = {
  CHANGES_REQUIRED: 'Требуется доработка', RECOMMEND_PILOT: 'Рекомендовано к апробации', REJECT: 'Не рекомендовано',
}
export const recommendations = ['CHANGES_REQUIRED', 'RECOMMEND_PILOT', 'REJECT'] as const
