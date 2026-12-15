import { api } from '@/shared/api/client'
import type {
  Assessment, CreateAssessmentRequest, CreateRequirementRequest, Requirement, RequirementProgress,
  RequirementAction, RequirementDecisionRequest, ReviewPage, SubmitRequirementRequest, SubmittedPullRequest,
} from './types'

const path = (projectId: string) => `/review/projects/${encodeURIComponent(projectId)}`
const requirementPath = (projectId: string, id: string) => `${path(projectId)}/requirements/${encodeURIComponent(id)}`
const pagination = (page: number, size: number) => `?page=${page}&size=${size}`

export const reviewApi = {
  getRequirements(projectId: string, page = 0, size = 20) {
    return api<ReviewPage<Requirement>>(`${path(projectId)}/requirements${pagination(page, size)}`)
  },
  getRequirementProgress(projectId: string) {
    return api<RequirementProgress>(`${path(projectId)}/requirements/progress`)
  },
  getRequirement(projectId: string, id: string) {
    return api<Requirement>(requirementPath(projectId, id))
  },
  createRequirement(projectId: string, request: CreateRequirementRequest) {
    return api<Requirement>(`${path(projectId)}/requirements`, { method: 'POST', body: JSON.stringify(request) })
  },
  submitRequirement(projectId: string, id: string, request: SubmitRequirementRequest) {
    return api<Requirement>(`${requirementPath(projectId, id)}/submissions`, { method: 'POST', body: JSON.stringify(request) })
  },
  withdrawSubmission(projectId: string, id: string, expectedVersion: number) {
    return api<Requirement>(`${requirementPath(projectId, id)}/submissions?expectedVersion=${expectedVersion}`, { method: 'DELETE' })
  },
  decideRequirement(projectId: string, id: string, request: RequirementDecisionRequest) {
    return api<Requirement>(`${requirementPath(projectId, id)}/decisions`, { method: 'POST', body: JSON.stringify(request) })
  },
  getHistory(projectId: string, id: string, page = 0, size = 20) {
    return api<ReviewPage<RequirementAction>>(`${requirementPath(projectId, id)}/history${pagination(page, size)}`)
  },
  getPullRequest(projectId: string, id: string) {
    return api<SubmittedPullRequest>(`${requirementPath(projectId, id)}/pull-request`)
  },
  getAssessments(projectId: string, page = 0, size = 20) {
    return api<ReviewPage<Assessment>>(`${path(projectId)}/assessments${pagination(page, size)}`)
  },
  createAssessment(projectId: string, request: CreateAssessmentRequest) {
    return api<Assessment>(`${path(projectId)}/assessments`, { method: 'POST', body: JSON.stringify(request) })
  },
}
