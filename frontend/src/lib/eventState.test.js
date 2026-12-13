import { describe, expect, it } from 'vitest'
import { bookingState } from './eventState'

const now = new Date('2030-01-01T10:00:00Z')
const event = (overrides = {}) => ({
  eventDateTime: '2030-02-01T10:00:00Z',
  seatsAvailable: 10,
  ...overrides,
})

describe('bookingState', () => {
  it('is available for a future event with seats left', () => {
    expect(bookingState(event(), now)).toEqual({ canBook: true, label: 'Book' })
  })

  it('is sold out when no seats are left', () => {
    expect(bookingState(event({ seatsAvailable: 0 }), now)).toEqual({ canBook: false, label: 'Sold out' })
  })

  it('is closed once the event has started', () => {
    expect(bookingState(event({ eventDateTime: '2029-12-31T10:00:00Z' }), now)).toEqual({
      canBook: false,
      label: 'Event started',
    })
  })

  it('treats an event that starts exactly now as started', () => {
    expect(bookingState(event({ eventDateTime: '2030-01-01T10:00:00Z' }), now).canBook).toBe(false)
  })

  it('reports "Event started" even when it is also sold out', () => {
    const past = event({ eventDateTime: '2029-12-31T10:00:00Z', seatsAvailable: 0 })
    expect(bookingState(past, now).label).toBe('Event started')
  })
})
