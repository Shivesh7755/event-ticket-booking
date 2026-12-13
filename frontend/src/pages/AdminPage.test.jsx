import { fireEvent, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '../lib/api'
import { apiError, renderPage } from '../test/render'
import AdminPage from './AdminPage'

vi.mock('../lib/api', () => ({
  api: {
    searchEvents: vi.fn(),
    createEvent: vi.fn(),
    updateEvent: vi.fn(),
    deleteEvent: vi.fn(),
    addSeats: vi.fn(),
    setUnauthorizedHandler: vi.fn(),
  },
}))

const events = [
  { id: 1, eventCode: 'ROCK-1', name: 'Rock Night', venue: 'City Arena', category: 'concert',
    eventDateTime: '2099-01-01T10:00:00Z', ticketPrice: 25, seatsAvailable: 5 },
  { id: 2, eventCode: 'TECH-1', name: 'Tech Summit', venue: 'Expo Hall', category: 'conference',
    eventDateTime: '2099-02-01T10:00:00Z', ticketPrice: 100, seatsAvailable: 0 },
]

async function fillEventForm(dialog, { code, name, venue, category, when, price, seats }) {
  await userEvent.type(within(dialog).getByLabelText('Event code'), code)
  await userEvent.type(within(dialog).getByLabelText('Name'), name)
  await userEvent.type(within(dialog).getByLabelText('Venue'), venue)
  await userEvent.type(within(dialog).getByLabelText('Category'), category)
  fireEvent.change(within(dialog).getByLabelText('Date and time'), { target: { value: when } })
  await userEvent.type(within(dialog).getByLabelText('Ticket price'), price)
  await userEvent.type(within(dialog).getByLabelText('Seats available'), seats)
}

describe('AdminPage', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    api.searchEvents.mockResolvedValue(events)
  })

  it('lists every event with its code, price and seats', async () => {
    renderPage(<AdminPage />)

    expect(await screen.findByText('ROCK-1')).toBeInTheDocument()
    expect(screen.getByText('TECH-1')).toBeInTheDocument()
    expect(api.searchEvents).toHaveBeenCalledWith({})
  })

  it('creates an event from the form', async () => {
    api.createEvent.mockResolvedValue({ id: 3 })
    renderPage(<AdminPage />)
    await screen.findByText('ROCK-1')

    await userEvent.click(screen.getByRole('button', { name: 'Add event' }))
    const dialog = screen.getByRole('dialog')
    await fillEventForm(dialog, {
      code: 'NEW-1', name: 'New Show', venue: 'Hall A', category: 'theatre',
      when: '2099-05-01T18:00', price: '40', seats: '120',
    })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Create event' }))

    expect(api.createEvent).toHaveBeenCalledWith({
      eventCode: 'NEW-1', name: 'New Show', venue: 'Hall A', category: 'theatre',
      eventDateTime: new Date('2099-05-01T18:00').toISOString(), ticketPrice: 40, seatsAvailable: 120,
    })
    expect(await screen.findByRole('status')).toHaveTextContent(/event created/i)
    expect(api.searchEvents).toHaveBeenCalledTimes(2)
  })

  it('shows a duplicate event code error inside the form', async () => {
    api.createEvent.mockRejectedValue(apiError("An event with code 'ROCK-1' already exists", 409))
    renderPage(<AdminPage />)
    await screen.findByText('ROCK-1')

    await userEvent.click(screen.getByRole('button', { name: 'Add event' }))
    const dialog = screen.getByRole('dialog')
    await fillEventForm(dialog, {
      code: 'ROCK-1', name: 'Copy', venue: 'Hall A', category: 'concert',
      when: '2099-05-01T18:00', price: '40', seats: '10',
    })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Create event' }))

    expect(await within(dialog).findByRole('alert')).toHaveTextContent("An event with code 'ROCK-1' already exists")
  })

  it('edits an existing event without sending the seat count', async () => {
    api.updateEvent.mockResolvedValue({})
    renderPage(<AdminPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Edit ROCK-1' }))
    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getByLabelText('Name')).toHaveValue('Rock Night')
    await userEvent.clear(within(dialog).getByLabelText('Name'))
    await userEvent.type(within(dialog).getByLabelText('Name'), 'Rock Night Reloaded')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Save changes' }))

    expect(api.updateEvent).toHaveBeenCalledTimes(1)
    const [id, body] = api.updateEvent.mock.calls[0]
    expect(id).toBe(1)
    expect(body).toMatchObject({ eventCode: 'ROCK-1', name: 'Rock Night Reloaded', ticketPrice: 25 })
    expect(body).not.toHaveProperty('seatsAvailable')
    expect(await screen.findByRole('status')).toHaveTextContent(/event updated/i)
  })

  it('deletes an event after confirmation', async () => {
    api.deleteEvent.mockResolvedValue(null)
    renderPage(<AdminPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Delete ROCK-1' }))
    expect(api.deleteEvent).not.toHaveBeenCalled()
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete event' }))

    expect(api.deleteEvent).toHaveBeenCalledWith(1)
    expect(await screen.findByRole('status')).toHaveTextContent(/event deleted/i)
  })

  it('explains why an event with bookings cannot be deleted', async () => {
    api.deleteEvent.mockRejectedValue(apiError('This event already has bookings and cannot be deleted', 409))
    renderPage(<AdminPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Delete ROCK-1' }))
    await userEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete event' }))

    expect(await within(screen.getByRole('dialog')).findByRole('alert'))
      .toHaveTextContent('This event already has bookings and cannot be deleted')
  })

  it('adds seats to an event', async () => {
    api.addSeats.mockResolvedValue({})
    renderPage(<AdminPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Add seats TECH-1' }))
    const dialog = screen.getByRole('dialog')
    await userEvent.type(within(dialog).getByLabelText('Seats to add'), '25')
    await userEvent.click(within(dialog).getByRole('button', { name: 'Add seats' }))

    expect(api.addSeats).toHaveBeenCalledWith(2, 25)
    expect(await screen.findByRole('status')).toHaveTextContent(/25 seats added/i)
  })
})
