import { api } from '@/shared/api/client'
import type { Profile, UpdateProfileRequest } from './types'

export const profileApi = {
  getMe() {
    return api<Profile>('/profiles/me')
  },

  getById(id: string) {
    return api<Profile>(`/profiles/${encodeURIComponent(id)}`)
  },

  getByUsername(username: string) {
    return api<Profile>(`/profiles/username/${encodeURIComponent(username)}`)
  },

  updateMe(request: UpdateProfileRequest) {
    return api<Profile>('/profiles/me', {
      method: 'PUT',
      body: JSON.stringify(request),
    })
  },
}
