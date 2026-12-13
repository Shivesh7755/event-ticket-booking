import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { api, ApiError } from './api'
import { session } from './session'

function mockFetch(status, body) {
  const fetchMock = vi.fn().mockResolvedValue({
    ok: status >= 200 && status < 300,
    status,
    text: async () => (body === undefined ? '' : JSON.stringify(body)),
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

describe('api client', () => {
  beforeEach(() => session.clear())
  afterEach(() => vi.unstubAllGlobals())

  it('sends the JWT as a Bearer token when logged in', async () => {
    session.save({ token: 'abc123', user: { id: 1 } })
    const fetchMock = mockFetch(200, [])

    await api.listEvents()

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/events')
    expect(options.headers.Authorization).toBe('Bearer abc123')
  })

  it('does not send an Authorization header when logged out', async () => {
    const fetchMock = mockFetch(200, { token: 't', user: {} })

    await api.login('a@b.com', 'secret123')

    const [, options] = fetchMock.mock.calls[0]
    expect(options.headers.Authorization).toBeUndefined()
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({ email: 'a@b.com', password: 'secret123' })
  })

  it('builds the search query and skips empty filters', async () => {
    const fetchMock = mockFetch(200, [])

    await api.searchEvents({ name: 'rock', venue: '', category: 'concert', minPrice: '', maxPrice: '50' })

    expect(fetchMock.mock.calls[0][0]).toBe('/api/events/search?name=rock&category=concert&maxPrice=50')
  })

  it('posts the ticket count when booking', async () => {
    const fetchMock = mockFetch(201, { id: 9 })

    await api.bookEvent(7, 3)

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/events/7/book')
    expect(JSON.parse(options.body)).toEqual({ tickets: 3 })
  })

  it('posts the seat count when adding seats', async () => {
    const fetchMock = mockFetch(200, {})

    await api.addSeats(7, 50)

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/events/7/add-seats')
    expect(JSON.parse(options.body)).toEqual({ seats: 50 })
  })

  it('throws an ApiError carrying the server message and status', async () => {
    mockFetch(409, { status: 409, message: 'This event is sold out' })

    await expect(api.bookEvent(7, 1)).rejects.toMatchObject({
      name: 'ApiError',
      status: 409,
      message: 'This event is sold out',
    })
  })

  it('exposes field errors from validation failures', async () => {
    mockFetch(400, { status: 400, message: 'Validation failed', fieldErrors: { email: 'must be a well-formed email address' } })

    const error = await api.register('A', 'bad', 'x').catch((e) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.fieldErrors.email).toBe('must be a well-formed email address')
  })

  it('handles empty responses such as 204 No Content', async () => {
    mockFetch(204, undefined)

    await expect(api.deleteEvent(3)).resolves.toBeNull()
  })

  it('calls the unauthorized handler when the token is rejected', async () => {
    const onUnauthorized = vi.fn()
    api.setUnauthorizedHandler(onUnauthorized)
    session.save({ token: 'expired', user: {} })
    mockFetch(401, { status: 401, message: 'Authentication is required' })

    await expect(api.myBookings()).rejects.toMatchObject({ status: 401 })

    expect(onUnauthorized).toHaveBeenCalledTimes(1)
  })

  it('does not treat a wrong password as an expired session', async () => {
    const onUnauthorized = vi.fn()
    api.setUnauthorizedHandler(onUnauthorized)
    mockFetch(401, { status: 401, message: 'Invalid email or password' })

    await expect(api.login('a@b.com', 'wrong')).rejects.toMatchObject({ message: 'Invalid email or password' })

    expect(onUnauthorized).not.toHaveBeenCalled()
  })

  it('reports a friendly error when the server cannot be reached', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    await expect(api.listEvents()).rejects.toMatchObject({ status: 0 })
  })
})
