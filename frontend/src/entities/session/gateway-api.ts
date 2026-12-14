import { api, getCsrfToken, login } from '@/shared/api/client'

export interface GatewaySession {
  userId: string
  username: string | null
}

export const gatewayApi = {
  getSession() {
    return api<GatewaySession>('/session', { cache: 'no-store' }, false)
  },
  getCsrfToken,
  login,
  async logout() {
    const csrf = await getCsrfToken()
    // Native navigation follows the gateway's OIDC logout redirect across origins.
    const form = document.createElement('form')
    form.method = 'POST'
    form.action = '/logout'
    form.style.display = 'none'
    const input = document.createElement('input')
    input.type = 'hidden'
    input.name = csrf.parameterName
    input.value = csrf.token
    form.append(input)
    document.body.append(form)
    form.submit()
  },
}
