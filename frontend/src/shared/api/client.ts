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

interface CsrfResponse {
  token: string
  headerName: string
  parameterName: string
}

async function getCsrfToken(): Promise<CsrfResponse> {
  const response = await fetch('/api/csrf', {
    credentials: 'same-origin',
    cache: 'no-store',
  })

  if (!response.ok) {
    throw new ApiError(
      'Failed to obtain CSRF token',
      response.status
    )
  }

  return response.json()
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
    const csrf = await getCsrfToken()
    headers.set(csrf.headerName, csrf.token)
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
  if (response.headers.get('Content-Type')?.includes('text/plain') || headers.get('Accept') === 'text/plain') {
    return await response.text() as T
  }
  return response.json() as Promise<T>
}
