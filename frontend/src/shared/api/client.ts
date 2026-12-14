export class ApiError extends Error {
  status: number
  problem?: ProblemDetail

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message)
    this.name = 'ApiError'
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
  message?: string
  error?: string
}

export interface CsrfResponse {
  token: string
  headerName: string
  parameterName: string
}

let redirecting = false

export function login() {
  if (redirecting) return
  redirecting = true
  window.location.assign('/oauth2/authorization/devhub')
}

export function getCsrfToken(): Promise<CsrfResponse> {
  return api<CsrfResponse>('/csrf', { cache: 'no-store' }, false)
}

export async function api<T>(
  path: string,
  init: RequestInit = {},
  redirectOnUnauthorized = true,
): Promise<T> {
  const method = (init.method ?? 'GET').toUpperCase()
  const headers = new Headers(init.headers)
  if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
    const csrf = await getCsrfToken()
    headers.set(csrf.headerName, csrf.token)
  }
  if (init.body && !headers.has('Content-Type') && typeof init.body === 'string') {
    headers.set('Content-Type', 'application/json')
  }
  if (!headers.has('Accept')) headers.set('Accept', 'application/json, application/problem+json')

  const response = await fetch(`/api${path}`, {
    ...init,
    method,
    headers,
    credentials: 'same-origin',
  })

  if (!response.ok) {
    if (response.status === 401 && redirectOnUnauthorized && path !== '/auth/register'
      && window.location.pathname !== '/' && window.location.pathname !== '/register') {
      login()
    }
    let problem: ProblemDetail | undefined
    try {
      const value: unknown = await response.json()
      if (value && typeof value === 'object' && !Array.isArray(value)) problem = value as ProblemDetail
    } catch { /* Error bodies may be empty or not JSON. */ }
    const messages = [problem?.detail, problem?.message, problem?.title, problem?.error]
    const message = messages.find(value => typeof value === 'string' && value.trim())
    const fallback: Record<number, string> = {
      400: 'Некорректный запрос',
      401: 'Необходимо войти в аккаунт',
      403: 'Недостаточно прав или сессия устарела',
      404: 'Данные не найдены',
      409: 'Конфликт данных. Обновите страницу и попробуйте снова',
      429: 'Слишком много запросов',
      502: 'Сервис временно недоступен',
      503: 'Сервис временно недоступен',
      504: 'Сервис не ответил вовремя',
    }
    throw new ApiError(message ?? fallback[response.status] ?? `Ошибка запроса (${response.status})`, response.status, problem)
  }

  if (response.status === 204 || response.status === 205 || method === 'HEAD') return undefined as T
  if (response.headers.get('Content-Type')?.includes('text/plain') || headers.get('Accept') === 'text/plain') {
    return await response.text() as T
  }
  return response.json() as Promise<T>
}
