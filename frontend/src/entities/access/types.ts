export const projectRoles = ['VIEWER', 'DEVELOPER', 'MAINTAINER'] as const
export type ProjectRole = typeof projectRoles[number]
export type ProjectPermission =
  | 'READ_PROJECT' | 'EDIT_PROJECT'
  | 'READ_REPOSITORY' | 'WRITE_REPOSITORY' | 'MANAGE_REPOSITORIES'
  | 'VIEW_MEMBERS' | 'MANAGE_MEMBERS'
  | 'ARCHIVE_PROJECT' | 'CHANGE_VISIBILITY'

export interface ProjectMember {
  id: string
  projectId: string
  userId: string
  role: ProjectRole
  createdAt: string
  updatedAt: string
}

export interface UpdateMemberRequest {
  role: ProjectRole
}

export const roleLabels: Record<ProjectRole, string> = {
  VIEWER: 'Наблюдатель',
  DEVELOPER: 'Разработчик',
  MAINTAINER: 'Сопровождающий',
}
