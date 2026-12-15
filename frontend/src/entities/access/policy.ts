import type { Role } from '../account/types'
import type { ProjectPermission } from './types'

export const PROJECT_CREATOR_ROLES = ['STUDENT', 'TEACHER', 'ADMIN'] as const satisfies readonly Role[]
export const REGISTRY_ROLES = ['TEACHER', 'EXPERT', 'ADMIN'] as const satisfies readonly Role[]
export const REVIEWER_ROLES = ['EXPERT', 'ADMIN'] as const satisfies readonly Role[]
export const ADMIN_ROLES = ['ADMIN'] as const satisfies readonly Role[]

export function hasAnyRole(roles: readonly Role[], required: readonly Role[]): boolean {
  return required.some(role => roles.includes(role))
}

type PermissionCheck = (permission: ProjectPermission) => boolean

// Matches review-service's requireReadAccess and implementation history access.
export function canReadReview(hasPermission: PermissionCheck, reviewer: boolean): boolean {
  return hasPermission('READ_PROJECT') && (reviewer || hasPermission('VIEW_MEMBERS'))
}

export function canOpenProjectSettings(hasPermission: PermissionCheck): boolean {
  return hasPermission('EDIT_PROJECT') || hasPermission('ARCHIVE_PROJECT')
}
