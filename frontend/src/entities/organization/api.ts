import { api } from '@/shared/api/client'

export const organizationTypes = ['UNIVERSITY', 'INSTITUTE', 'DEPARTMENT', 'ACADEMIC_GROUP', 'ADMINISTRATIVE_UNIT'] as const
export type OrganizationType = typeof organizationTypes[number]
export interface OrganizationUnit {
  id: string
  type: OrganizationType
  name: string
  code: string
  parentId: string | null
}
export const organizationLabels: Record<OrganizationType, string> = {
  UNIVERSITY: 'Университет', INSTITUTE: 'Институт', DEPARTMENT: 'Кафедра',
  ACADEMIC_GROUP: 'Учебная группа', ADMINISTRATIVE_UNIT: 'Подразделение',
}
export const parentTypes: Record<OrganizationType, readonly OrganizationType[]> = {
  UNIVERSITY: [], INSTITUTE: ['UNIVERSITY'], DEPARTMENT: ['UNIVERSITY', 'INSTITUTE'],
  ACADEMIC_GROUP: ['INSTITUTE', 'DEPARTMENT'],
  ADMINISTRATIVE_UNIT: ['UNIVERSITY', 'INSTITUTE', 'DEPARTMENT', 'ADMINISTRATIVE_UNIT'],
}
export const organizationApi = {
  getAll() {
    return api<OrganizationUnit[]>('/organization/units')
  },
  create(request: Omit<OrganizationUnit, 'id'>) {
    return api<OrganizationUnit>('/organization/units', { method: 'POST', body: JSON.stringify(request) })
  },
  update(id: string, request: Pick<OrganizationUnit, 'name' | 'code'>) {
    return api<OrganizationUnit>(`/organization/units/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(request) })
  },
}
