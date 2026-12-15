import { computed, type MaybeRef } from 'vue'
import type { Role } from '../account/types'
import { ADMIN_ROLES, PROJECT_CREATOR_ROLES, REGISTRY_ROLES, REVIEWER_ROLES, hasAnyRole } from '../access/policy'
import { useSession } from './session'

export function useRoles(enabled: MaybeRef<boolean> = true) {
  const session = useSession(enabled)
  const roles = computed<readonly Role[]>(() => session.isError.value ? [] : session.data.value?.roles ?? [])
  const hasRole = (role: Role) => roles.value.includes(role)
  return {
    ...session,
    roles,
    hasRole,
    isAdmin: computed(() => hasAnyRole(roles.value, ADMIN_ROLES)),
    isStudent: computed(() => hasRole('STUDENT')),
    isReviewer: computed(() => hasAnyRole(roles.value, REVIEWER_ROLES)),
    canCreateProject: computed(() => hasAnyRole(roles.value, PROJECT_CREATOR_ROLES)),
    canSeeProjectRegistry: computed(() => hasAnyRole(roles.value, REGISTRY_ROLES)),
  }
}
