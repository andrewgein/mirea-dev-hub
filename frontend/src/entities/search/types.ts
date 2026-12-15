import type { PersonalProjectScope, ProjectType, ProjectStatus } from '@/entities/project/types'
import type { ImplementationStatus } from '@/entities/implementation/types'

export type SearchSort = 'RELEVANCE' | 'NEWEST' | 'OLDEST'

export interface SearchParams {
  q?: string
  type?: ProjectType
  status?: ProjectStatus
  implementationStatus?: ImplementationStatus
  ownerId?: string
  scope?: PersonalProjectScope | 'GLOBAL'
  sort?: SearchSort
  offset?: number
  limit?: number
}

// SearchProjectResponse has no version field; visibility is a String in Kotlin.
export interface SearchProject {
  id: string
  ownerId: string
  name: string
  description: string
  type: ProjectType
  status: ProjectStatus
  implementationStatus: ImplementationStatus
  visibility: string
  createdAt: string
  updatedAt: string
}

export interface SearchResponse {
  projects: SearchProject[]
  hasNext: boolean
  nextOffset: number | null
}

export const searchSortLabels: Record<SearchSort, string> = {
  RELEVANCE: 'По релевантности',
  NEWEST: 'Сначала новые',
  OLDEST: 'Сначала старые',
}
