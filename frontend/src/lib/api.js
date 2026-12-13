import { session } from './session'

// In development Vite proxies /api to the backend. For a deployed build set VITE_API_URL
// to the backend address, for example https://my-backend.example.com
const BASE = `${(import.meta.env.VITE_API_URL ?? '').replace(/\/$/, '')}/api`

/** An error answered by the backend (or a network failure when status is 0). */
export class ApiError extends Error {
  constructor(status, message, fieldErrors) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors ?? {}
  }
}

let unauthorizedHandler = null

function queryString(params) {
  if (!params) return ''
  const search = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') search.append(key, value)
  })
  const text = search.toString()
  return text ? `?${text}` : ''
}

async function request(path, { method = 'GET', body, params, auth = true } = {}) {
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = auth ? session.getToken() : null
  if (token) headers.Authorization = `Bearer ${token}`

  let response
  try {
    response = await fetch(`${BASE}${path}${queryString(params)}`, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Please check your connection and try again.')
  }

  const text = await response.text()
  const data = text ? JSON.parse(text) : null

  if (!response.ok) {
    // A rejected token (expired/invalid) means the session is over: let the app log the user out.
    if (response.status === 401 && token && unauthorizedHandler) unauthorizedHandler()
    throw new ApiError(response.status, data?.message ?? 'Something went wrong', data?.fieldErrors)
  }
  return data
}

export const api = {
  setUnauthorizedHandler(handler) {
    unauthorizedHandler = handler
  },

  // Auth
  register: (name, email, password) =>
    request('/auth/register', { method: 'POST', body: { name, email, password }, auth: false }),
  login: (email, password) =>
    request('/auth/login', { method: 'POST', body: { email, password }, auth: false }),

  // Events
  listEvents: () => request('/events'),
  searchEvents: (filters) => request('/events/search', { params: filters }),
  createEvent: (event) => request('/events', { method: 'POST', body: event }),
  updateEvent: (id, event) => request(`/events/${id}`, { method: 'PUT', body: event }),
  deleteEvent: (id) => request(`/events/${id}`, { method: 'DELETE' }),
  addSeats: (id, seats) => request(`/events/${id}/add-seats`, { method: 'POST', body: { seats } }),

  // Bookings
  bookEvent: (id, tickets) => request(`/events/${id}/book`, { method: 'POST', body: { tickets } }),
  myBookings: () => request('/bookings/me'),
  cancelBooking: (id) => request(`/bookings/${id}/cancel`, { method: 'POST' }),
}
