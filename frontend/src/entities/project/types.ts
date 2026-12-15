export const projectTypes = ['COURSEWORK', 'GRADUATION_WORK', 'HACKATHON', 'RESEARCH', 'PERSONAL', 'OTHER'] as const
export const projectStatuses = ['IN_DEVELOPMENT', 'SUSPENDED', 'COMPLETED', 'ARCHIVED'] as const
export const projectVisibilities = ['PRIVATE', 'RESTRICTED', 'UNIVERSITY'] as const

export type ProjectType = typeof projectTypes[number]
export type ProjectStatus = typeof projectStatuses[number]
export type ProjectVisibility = typeof projectVisibilities[number]

export interface Project {
  id: string
  ownerId: string
  name: string
  description: string
  type: ProjectType
  status: ProjectStatus
  visibility: ProjectVisibility
  createdAt: string
  updatedAt: string
  version: number
}

export interface CreateProjectRequest {
  name: string
  description?: string
  type: ProjectType
  visibility?: ProjectVisibility
}

export interface UpdateProjectRequest {
  name: string
  description: string
  type: ProjectType
  status: ProjectStatus
  visibility: ProjectVisibility
}

export type PersonalProjectScope = 'PERSONAL' | 'OWNED' | 'MEMBER'

export interface PageParams {
  page?: number
  size?: number
  sort?: string | string[]
}

export interface ProjectListParams extends PageParams {
  type?: ProjectType
  status?: ProjectStatus
}

export interface ProjectPage {
  content: Project[]
  page: { number: number; size: number; totalElements: number; totalPages: number }
}

export const typeLabels: Record<ProjectType, string> = {
  COURSEWORK: 'Курсовая работа', GRADUATION_WORK: 'Выпускная работа',
  HACKATHON: 'Хакатон', RESEARCH: 'Исследование', PERSONAL: 'Личный проект', OTHER: 'Другое',
}
export const statusLabels: Record<ProjectStatus, string> = {
  IN_DEVELOPMENT: 'В разработке', SUSPENDED: 'Приостановлен', COMPLETED: 'Завершён', ARCHIVED: 'В архиве',
}
export const visibilityLabels: Record<ProjectVisibility, string> = {
  PRIVATE: 'Закрытый', RESTRICTED: 'Ограниченный', UNIVERSITY: 'Открытый',
}

export const visibilityDescriptions: Record<ProjectVisibility, string> = {
  PRIVATE: 'Только владелец и приглашённые участники. Экспертиза недоступна.',
  RESTRICTED: 'Владелец, участники и эксперты. Остальные пользователи не видят проект.',
  UNIVERSITY: 'Информация доступна пользователям университета. Код — участникам с соответствующими правами и экспертам.',
}
