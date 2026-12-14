import { api } from '@/shared/api/client'
import type {
  Repository, CreateRepositoryRequest, GitCredentials, Branch, Commit, Issue,
  PullRequest, PullRequestSummary, CreatePullRequestRequest, MergePullRequestRequest,
} from './types'

const path = (id: string) => `/repositories/${encodeURIComponent(id)}`
const projectPath = (id: string) => `/repositories/project/${encodeURIComponent(id)}`

export const repositoryApi = {
  getAll(projectId: string) {
    return api<Repository[]>(projectPath(projectId))
  },
  create(projectId: string, request: CreateRepositoryRequest) {
    return api<Repository>(projectPath(projectId), {
      method: 'POST', body: JSON.stringify(request),
    })
  },
  getById(id: string) { return api<Repository>(path(id)) },
  getBranches(id: string, page = 1) { return api<Branch[]>(`${path(id)}/branches?page=${page}`) },
  getCommits(id: string, page = 1) { return api<Commit[]>(`${path(id)}/commits?page=${page}`) },
  getIssues(id: string, page = 1) { return api<Issue[]>(`${path(id)}/issues?page=${page}`) },
  getPullRequests(id: string, page = 1) { return api<PullRequestSummary[]>(`${path(id)}/pulls?page=${page}`) },
  getPullRequest(id: string, number: number) { return api<PullRequest>(`${path(id)}/pulls/${number}`) },
  getPullRequestDiff(id: string, number: number) {
    return api<string>(`${path(id)}/pulls/${number}/diff`, { headers: { Accept: 'text/plain' } })
  },
  createPullRequest(id: string, request: CreatePullRequestRequest) {
    return api<PullRequest>(`${path(id)}/pulls`, { method: 'POST', body: JSON.stringify(request) })
  },
  mergePullRequest(id: string, number: number, request: MergePullRequestRequest) {
    return api<void>(`${path(id)}/pulls/${number}/merge`, { method: 'POST', body: JSON.stringify(request) })
  },
  rotateCredentials() {
    return api<GitCredentials>('/repositories/credentials/rotate', { method: 'POST', cache: 'no-store' })
  },
}
