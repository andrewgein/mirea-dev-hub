import { api } from '@/shared/api/client'
import type { CreateProjectRequest, PageParams, PersonalProjectScope, Project, ProjectListParams, ProjectPage, UpdateProjectRequest } from './types'

function query(params: ProjectListParams): string {
  const values = new URLSearchParams()
  if (params.page !== undefined) values.set('page', String(params.page))
  if (params.size !== undefined) values.set('size', String(params.size))
  if (params.type) values.set('type', params.type)
  if (params.status) values.set('status', params.status)
  if (params.sort) {
    for (const sort of typeof params.sort === 'string' ? [params.sort] : params.sort) values.append('sort', sort)
  }
  return values.size ? `?${values}` : ''
}

export const projectApi = {
  getAll(params: ProjectListParams = {}) {
    return api<ProjectPage>(`/projects${query(params)}`)
  },
  getOwned(params: PageParams = {}) {
    return api<ProjectPage>(`/projects/owned${query(params)}`)
  },
  getParticipating(scope: PersonalProjectScope, params: PageParams = {}) {
    const values = new URLSearchParams(query(params))
    values.set('scope', scope)
    return api<ProjectPage>(`/projects/participating?${values}`)
  },
  getById(id: string) {
    return api<Project>(`/projects/${encodeURIComponent(id)}`)
  },
  create(request: CreateProjectRequest) {
    return api<Project>('/projects', { method: 'POST', body: JSON.stringify(request) })
  },
  update(id: string, request: UpdateProjectRequest) {
    return api<Project>(`/projects/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(request) })
  },
  archive(id: string) {
    return api<Project>(`/projects/${encodeURIComponent(id)}/archive`, { method: 'POST' })
  },
}
