import { api } from '@/shared/api/client'
import type { Account, RegisterRequest, UpdateRolesRequest } from './types'

export const accountApi = {
  getMe(redirectOnUnauthorized = true) {
    return api<Account>('/auth/me', { cache: 'no-store' }, redirectOnUnauthorized)
  },

  register(request: RegisterRequest) {
    return api<Account>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(request),
    })
  },

  getById(id: string) {
    return api<Account>(`/auth/admin/accounts/${encodeURIComponent(id)}`)
  },

  updateRoles(id: string, request: UpdateRolesRequest) {
    return api<Account>(`/auth/admin/accounts/${encodeURIComponent(id)}/roles`, {
      method: 'PUT',
      body: JSON.stringify(request),
    })
  },
}
