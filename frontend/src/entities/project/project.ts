import { useQuery } from '@tanstack/vue-query'
import { api } from '../../shared/api/client'

export interface Project {
  id: string
  name: string
  description?: string
  status?: string
  type?: string
  visibility?: string
  implementationStatus?: string
  ownerUsername?: string
}

export interface ProjectPage {
  content: Project[]
  page: {
    number: number
    size: number
    totalElements: number
    totalPages: number
  }
}

export function useProjects(path = '/projects') {
  return useQuery({
    queryKey: ['projects', path],
    queryFn: () => api<ProjectPage | Project[]>(path),
  })
}

export function useProject(id: string) {
  return useQuery({
    queryKey: ['project', id],
    queryFn: () => api<Project>(`/projects/${id}`),
  })
}
