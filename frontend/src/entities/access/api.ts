import { api } from '@/shared/api/client'
import type { ProjectMember, ProjectPermission, UpdateMemberRequest } from './types'

function path(projectId: string) {
  return `/access/projects/${encodeURIComponent(projectId)}`
}

export const accessApi = {
  getMembers(projectId: string) {
    return api<ProjectMember[]>(`${path(projectId)}/members`)
  },
  getPermissions(projectId: string, redirectOnUnauthorized = true) {
    return api<ProjectPermission[]>(`${path(projectId)}/permissions`, {}, redirectOnUnauthorized)
  },
  setMember(projectId: string, userId: string, request: UpdateMemberRequest) {
    return api<ProjectMember>(`${path(projectId)}/members/${encodeURIComponent(userId)}`, {
      method: 'PUT', body: JSON.stringify(request),
    })
  },
  removeMember(projectId: string, userId: string) {
    return api<void>(`${path(projectId)}/members/${encodeURIComponent(userId)}`, { method: 'DELETE' })
  },
}
