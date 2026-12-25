import { DEMO_ENABLED, DEMO_ID } from '@/constants'

const storage = sessionStorage
let session = JSON.parse(storage.getItem('veripay-session') || 'null')
let demo = DEMO_ENABLED && !session && storage.getItem('veripay-mode') !== 'signed-out'
let refreshing
let version = 0

function claims(token) {
  return JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
}

export function identity() {
  if (demo) return { id: DEMO_ID, role: 'ROLE_USER', demo: true }
  if (!session) return null
  const { sub, role } = claims(session.accessToken)
  return { id: sub, role, demo: false }
}

export function setSession(tokens, sample = false) {
  version++
  refreshing = null
  demo = sample && DEMO_ENABLED
  session = tokens
  if (tokens) storage.setItem('veripay-session', JSON.stringify(tokens))
  else storage.removeItem('veripay-session')
  storage.setItem('veripay-mode', demo ? 'demo' : 'signed-out')
  return identity()
}

async function send(path, { method = 'GET', body, key }, token) {
  const headers = { Accept: 'application/json' }
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (token) headers.Authorization = 'Bearer ' + token
  if (key) headers['Idempotency-Key'] = key
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), path.startsWith('/auth/') ? 60000 : 18000)
  let response, payload
  try {
    response = await fetch('/api' + path, {
      headers, method, body: JSON.stringify(body), signal: controller.signal, cache: 'no-store',
    })
    payload = await response.json().catch(() => null)
  } catch {
    throw new Error('The gateway is unreachable. Check your connection and recent activity before retrying.')
  } finally {
    clearTimeout(timer)
  }
  if (!response.ok) {
    const fallback = { 401: 'Check your credentials and try again.', 403: 'Access denied.', 404: 'No matching record found.', 429: 'Too many requests. Please wait a moment.' }
    const error = new Error(payload?.detail || fallback[response.status] || 'Service unavailable. Try again shortly.')
    error.status = response.status
    throw error
  }
  return payload
}

async function renew() {
  if (!refreshing) {
    const original = session
    refreshing = send('/auth/refresh', { method: 'POST', body: { refreshToken: original.refreshToken } })
      .then(tokens => {
        if (original !== session) throw new Error('Account changed.')
        session = tokens
        storage.setItem('veripay-session', JSON.stringify(tokens))
      }).catch(error => {
        if (session === original && [401, 403].includes(error.status)) {
          setSession(null)
          window.dispatchEvent(new Event('session-ended'))
        }
        throw error
      }).finally(() => { refreshing = null })
  }
  return refreshing
}

export async function api(path, options = {}) {
  if (options.public) return send(path, options)
  if (demo) return (await import('./demoService')).simulate(path, options)
  if (!session) throw new Error('Please sign in.')
  const initialVersion = version
  if (claims(session.accessToken).exp * 1000 < Date.now() + 15000) await renew()
  const token = session?.accessToken
  if (initialVersion !== version) throw new Error('Account changed.')
  try {
    const data = await send(path, options, token)
    if (initialVersion !== version) throw new Error('Account changed.')
    return data
  } catch (error) {
    if (error.status !== 401 || version !== initialVersion || claims(token).exp * 1000 > Date.now()) throw error
    if (session.accessToken === token) await renew()
    if (version !== initialVersion) throw error
    return send(path, options, session.accessToken)
  }
}

export const post = (path, body, key) => api(path, { method: 'POST', body, key })
