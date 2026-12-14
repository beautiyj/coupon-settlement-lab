const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')

export class ApiError extends Error {
  constructor(status, message) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

async function request(path, options = {}) {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...(options.headers || {}) },
  })
  const text = await response.text()
  let data = null
  if (text) data = JSON.parse(text)
  if (!response.ok) {
    throw new ApiError(response.status, data?.message || `요청 실패 (${response.status})`)
  }
  return data
}

export function issueCoupon(payload) {
  return request('/api/coupons/issue', { method: 'POST', body: JSON.stringify(payload) })
}

export function getAdminSummary(eventId) {
  return request(`/api/admin/events/${eventId}/summary`)
}

export function retryDueSettlementTasks() {
  return request('/api/admin/settlement-tasks/retry-due', { method: 'POST' })
}

export function retrySettlementTask(taskId) {
  return request(`/api/admin/settlement-tasks/${taskId}/retry`, { method: 'POST' })
}

export function getSettlementTasks(eventId) {
  return request(`/api/admin/events/${eventId}/settlement-tasks`)
}
