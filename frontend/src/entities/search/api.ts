import { api } from '@/shared/api/client'
import type { SearchParams, SearchResponse } from './types'

export const searchApi = {
  searchProjects(params: SearchParams = {}) {
    const query = new URLSearchParams()
    if (params.q?.trim()) query.set('q', params.q.trim())
    if (params.type) query.set('type', params.type)
    if (params.status) query.set('status', params.status)
    if (params.implementationStatus) query.set('implementationStatus', params.implementationStatus)
    if (params.ownerId) query.set('ownerId', params.ownerId)
    if (params.scope) query.set('scope', params.scope)
    if (params.sort) query.set('sort', params.sort)
    if (params.offset !== undefined) query.set('offset', String(params.offset))
    if (params.limit !== undefined) query.set('limit', String(params.limit))
    return api<SearchResponse>(`/search/projects${query.size ? `?${query}` : ''}`)
  },
}
