import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '../lib/api'
import { apiError, renderPage } from '../test/render'
import MyBookingsPage from './MyBookingsPage'

vi.mock('../lib/api', () => ({
  api: { myBookings: vi.fn(), cancelBooking: vi.fn(), setUnauthorizedHandler: vi.fn() },
}))

const base = { eventId: 1, venue: 'City Arena', eventDateTime: '2099-01-01T10:00:00Z', bookedAt: '2030-01-01T10:00:00Z' }
const bookings = [
  { ...base, id: 1, eventCode: 'ROCK-1', eventName: 'Rock Night', tickets: 2, totalPrice: 50, status: 'CONFIRMED', cancellable: true },
  { ...base, id: 2, eventCode: 'JAZZ-1', eventName: 'Jazz Night', tickets: 1, totalPrice: 30, status: 'CANCELLED', cancellable: false },
  { ...base, id: 3, eventCode: 'OLD-1', eventName: 'Old Gig', tickets: 4, totalPrice: 80, status: 'CONFIRMED', cancellable: false,
    eventDateTime: '2020-01-01T10:00:00Z' },
]

describe('MyBookingsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.myBookings.mockResolvedValue(bookings)
  })

  it('lists the bookings with their status and total', async () => {
    renderPage(<MyBookingsPage />)

    expect(await screen.findByText('Rock Night')).toBeInTheDocument()
    expect(screen.getByText('Jazz Night')).toBeInTheDocument()
    expect(screen.getAllByText('Confirmed', { selector: '[data-status]' })).toHaveLength(2)
    expect(screen.getByText('Cancelled', { selector: '[data-status]' })).toBeInTheDocument()
    expect(screen.getByText(/50\.00/)).toBeInTheDocument()
  })

  it('shows the Cancel button only for bookings that can still be cancelled', async () => {
    renderPage(<MyBookingsPage />)
    await screen.findByText('Rock Night')

    expect(screen.getAllByRole('button', { name: /cancel booking/i })).toHaveLength(1)
    expect(screen.getByRole('button', { name: 'Cancel booking Rock Night' })).toBeInTheDocument()
  })

  it('asks for confirmation, cancels and reloads the list', async () => {
    api.cancelBooking.mockResolvedValue({ ...bookings[0], status: 'CANCELLED', cancellable: false })
    renderPage(<MyBookingsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Cancel booking Rock Night' }))
    expect(api.cancelBooking).not.toHaveBeenCalled()
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Yes, cancel booking' }))

    expect(api.cancelBooking).toHaveBeenCalledWith(1)
    expect(await screen.findByRole('status')).toHaveTextContent(/booking cancelled/i)
    expect(api.myBookings).toHaveBeenCalledTimes(2)
  })

  it('can back out of the confirmation without cancelling', async () => {
    renderPage(<MyBookingsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Cancel booking Rock Night' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Keep booking' }))

    expect(api.cancelBooking).not.toHaveBeenCalled()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('shows the server message when cancelling fails', async () => {
    api.cancelBooking.mockRejectedValue(apiError('Bookings cannot be cancelled after the event has started', 409))
    renderPage(<MyBookingsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Cancel booking Rock Night' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Yes, cancel booking' }))

    expect(await within(screen.getByRole('dialog')).findByRole('alert'))
      .toHaveTextContent('Bookings cannot be cancelled after the event has started')
  })

  it('shows an empty state when there are no bookings', async () => {
    api.myBookings.mockResolvedValue([])
    renderPage(<MyBookingsPage />)

    expect(await screen.findByText(/you have no bookings yet/i)).toBeInTheDocument()
  })
})
