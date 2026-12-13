import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '../lib/api'
import { apiError, renderPage } from '../test/render'
import EventsPage from './EventsPage'

vi.mock('../lib/api', () => ({
  api: {
    listEvents: vi.fn(),
    searchEvents: vi.fn(),
    bookEvent: vi.fn(),
    setUnauthorizedHandler: vi.fn(),
  },
}))

const events = [
  { id: 1, eventCode: 'ROCK-1', name: 'Rock Night', venue: 'City Arena', category: 'concert',
    eventDateTime: '2099-01-01T10:00:00Z', ticketPrice: 25, seatsAvailable: 5 },
  { id: 2, eventCode: 'TECH-1', name: 'Tech Summit', venue: 'Expo Hall', category: 'conference',
    eventDateTime: '2099-02-01T10:00:00Z', ticketPrice: 100, seatsAvailable: 0 },
]

describe('EventsPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.listEvents.mockResolvedValue(events)
    api.searchEvents.mockResolvedValue([events[0]])
  })

  it('lists the upcoming events and disables Book for sold-out ones', async () => {
    renderPage(<EventsPage />)

    expect(await screen.findByRole('heading', { name: 'Rock Night' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Tech Summit' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sold out' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Book' })).toBeEnabled()
  })

  it('books the chosen number of tickets and refreshes the list', async () => {
    api.bookEvent.mockResolvedValue({ id: 9 })
    renderPage(<EventsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Book' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Increase tickets' }))
    await userEvent.click(within(dialog).getByRole('button', { name: 'Confirm booking' }))

    expect(api.bookEvent).toHaveBeenCalledWith(1, 2)
    expect(await screen.findByRole('status')).toHaveTextContent(/booking confirmed/i)
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(api.listEvents).toHaveBeenCalledTimes(2)
  })

  it('keeps the dialog open and shows the server error when booking fails', async () => {
    api.bookEvent.mockRejectedValue(apiError('This event is sold out', 409))
    renderPage(<EventsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Book' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Confirm booking' }))

    expect(await within(screen.getByRole('dialog')).findByRole('alert')).toHaveTextContent('This event is sold out')
  })

  it('searches with the filters the user typed', async () => {
    renderPage(<EventsPage />)
    await screen.findByRole('heading', { name: 'Rock Night' })

    await userEvent.type(screen.getByLabelText('Event name'), 'rock')
    await userEvent.selectOptions(screen.getByLabelText('Category'), 'concert')
    await userEvent.click(screen.getByRole('button', { name: 'Search' }))

    expect(api.searchEvents).toHaveBeenCalledWith(expect.objectContaining({ name: 'rock', category: 'concert' }))
    expect(await screen.findByRole('heading', { name: 'Rock Night' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Tech Summit' })).not.toBeInTheDocument()
  })

  it('clears the filters and shows all upcoming events again', async () => {
    renderPage(<EventsPage />)
    await screen.findByRole('heading', { name: 'Rock Night' })
    await userEvent.type(screen.getByLabelText('Event name'), 'rock')
    await userEvent.click(screen.getByRole('button', { name: 'Search' }))

    await userEvent.click(screen.getByRole('button', { name: 'Clear' }))

    expect(await screen.findByRole('heading', { name: 'Tech Summit' })).toBeInTheDocument()
    expect(screen.getByLabelText('Event name')).toHaveValue('')
  })

  it('shows a friendly message when no events match', async () => {
    api.listEvents.mockResolvedValue([])
    renderPage(<EventsPage />)

    expect(await screen.findByText(/no events found/i)).toBeInTheDocument()
  })

  it('shows an error when the events cannot be loaded', async () => {
    api.listEvents.mockRejectedValue(apiError('Cannot reach the server', 0))
    renderPage(<EventsPage />)

    expect(await screen.findByRole('alert')).toHaveTextContent('Cannot reach the server')
  })
})
