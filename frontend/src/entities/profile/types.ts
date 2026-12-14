export interface Profile {
  id: string
  username: string
  firstName: string | null
  lastName: string | null
  middleName: string | null
  bio: string | null
  createdAt: string
  updatedAt: string
}

export interface UpdateProfileRequest {
  firstName: string
  lastName: string
  middleName?: string | null
  bio?: string | null
}
