import { api } from '@/shared/api/client'
import type {
  OrganizationUnit, OrganizationUnitType,
  CreateOrganizationUnitRequest, UpdateOrganizationUnitRequest,
} from './types'

const path = '/organization/units'
const unitPath = (id: string) => `${path}/${encodeURIComponent(id)}`

export const organizationApi = {
  getAll(type?: OrganizationUnitType) {
    return api<OrganizationUnit[]>(type ? `${path}?type=${encodeURIComponent(type)}` : path)
  },
  getById(id: string) {
    return api<OrganizationUnit>(unitPath(id))
  },
  getChildren(id: string) {
    return api<OrganizationUnit[]>(`${unitPath(id)}/children`)
  },
  create(request: CreateOrganizationUnitRequest) {
    return api<OrganizationUnit>(path, { method: 'POST', body: JSON.stringify(request) })
  },
  update(id: string, request: UpdateOrganizationUnitRequest) {
    return api<OrganizationUnit>(unitPath(id), { method: 'PUT', body: JSON.stringify(request) })
  },
}
