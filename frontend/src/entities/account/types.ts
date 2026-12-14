export const ROLES = [
  'USER',
  'STUDENT',
  'TEACHER',
  'EXPERT',
  'ADMIN',
] as const

export type Role = typeof ROLES[number]

export interface Account {
  id: string
  username: string
  email: string
  roles: Role[]
  enabled: boolean
  createdAt: string
}

export interface RegisterRequest {
  username: string
  email: string
  password: string
}

export interface UpdateRolesRequest {
  roles: Role[]
}
