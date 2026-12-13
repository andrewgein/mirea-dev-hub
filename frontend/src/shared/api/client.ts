export class ApiError extends Error {
  status: number
  problem?: ProblemDetail

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message)
    this.status = status
    this.problem = problem
  }
}

export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
}

function readCsrfToken(): string | null {
  const match = document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith('XSRF-TOKEN=') || cookie.startsWith('CSRF-TOKEN='))
  return match ? decodeURIComponent(match.split('=')[1]) : null
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (method !== 'GET' && method !== 'HEAD') {
    const csrf = readCsrfToken()
    if (csrf) headers.set('X-XSRF-TOKEN', csrf)
  }
  if (init.body && !headers.has('Content-Type')) headers.set('Content-Type', 'application/json')

  const response = await fetch(`/api${path}`, {
    ...init,
    method,
    headers,
    credentials: 'same-origin',
  })

  if (response.status === 401) window.location.assign('/oauth2/authorization/devhub')

  if (!response.ok) {
    let problem: ProblemDetail | undefined
    try { problem = await response.json() } catch { /* Problem details are optional. */ }
    throw new ApiError(problem?.detail ?? problem?.title ?? `Ошибка запроса (${response.status})`, response.status, problem)
  }

  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}
