import { api } from '@/shared/api/client'
import type { Account, AccountPage, RegisterRequest, UpdateRolesRequest } from './types'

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

  getAll(q = '', page = 0, size = 20) {
    const params = new URLSearchParams({ q, page: String(page), size: String(size) })
    return api<AccountPage>(`/auth/admin/accounts?${params}`, { cache: 'no-store' })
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
