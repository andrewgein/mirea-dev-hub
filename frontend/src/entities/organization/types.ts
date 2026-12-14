export type OrganizationUnitType =
  | 'UNIVERSITY'
  | 'INSTITUTE'
  | 'DEPARTMENT'
  | 'ACADEMIC_GROUP'
  | 'ADMINISTRATIVE_UNIT'

export interface OrganizationUnit {
  id: string
  type: OrganizationUnitType
  name: string
  code: string
  parentId: string | null
}

export interface CreateOrganizationUnitRequest {
  type: OrganizationUnitType
  name: string
  code: string
  parentId: string | null
}

export interface UpdateOrganizationUnitRequest {
  name: string
  code: string
}

export const organizationUnitTypeLabels: Record<OrganizationUnitType, string> = {
  UNIVERSITY: 'Университет',
  INSTITUTE: 'Институт',
  DEPARTMENT: 'Кафедра',
  ACADEMIC_GROUP: 'Учебная группа',
  ADMINISTRATIVE_UNIT: 'Административное подразделение',
}

export const organizationUnitTypes = Object.keys(organizationUnitTypeLabels) as OrganizationUnitType[]

export const allowedParentTypes: Record<OrganizationUnitType, OrganizationUnitType[]> = {
  UNIVERSITY: [],
  INSTITUTE: ['UNIVERSITY'],
  DEPARTMENT: ['UNIVERSITY', 'INSTITUTE'],
  ACADEMIC_GROUP: ['INSTITUTE', 'DEPARTMENT'],
  ADMINISTRATIVE_UNIT: ['UNIVERSITY', 'INSTITUTE', 'DEPARTMENT', 'ADMINISTRATIVE_UNIT'],
}
