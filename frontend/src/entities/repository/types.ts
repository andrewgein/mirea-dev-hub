export type RepositoryStatus = 'PENDING' | 'READY' | 'SYNC_ERROR'

export interface Repository {
  id: string
  projectId: string
  ownerUsername: string
  name: string
  status: RepositoryStatus
  cloneUrl: string | null
  createdAt: string
}

export interface RepositoryBrowserInfo { defaultBranch: string | null; empty: boolean }
export interface RepositoryEntry {
  name: string
  path: string
  type: string
  sha: string
  size: number
}
export interface RepositoryFile {
  entry: RepositoryEntry
  content: string | null
  unavailableReason: 'TOO_LARGE' | 'BINARY' | 'UNSUPPORTED_TYPE' | 'UNAVAILABLE' | null
}

export interface CreateRepositoryRequest { name: string }
export interface GitCredentials { username: string; password: string }
export interface Branch { name: string; commit: string; protected: boolean }
export interface Commit { sha: string; message: string; author: string; createdAt: string }
export interface CommitDetail extends Commit {
  parents: string[]
  files: string[]
}
export interface CommitDiff { content: string; truncated: boolean }
export interface Issue {
  number: number
  title: string
  body: string
  state: string
  author: string
  htmlUrl: string
  createdAt: string
}
export interface PullRequestSummary extends Issue { merged: boolean }
export interface PullRequest {
  number: number
  title: string
  body: string
  state: string
  merged: boolean
  head: string
  base: string
  headCommitId: string
  author: string
}
export interface CreatePullRequestRequest {
  title: string
  body: string
  head: string
  base: string
}
export interface MergePullRequestRequest { headCommitId: string }
export const repositoryStatusLabels: Record<RepositoryStatus, string> = {
  PENDING: 'Создаётся', READY: 'Готов', SYNC_ERROR: 'Ошибка синхронизации',
}
