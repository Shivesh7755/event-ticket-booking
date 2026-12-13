import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import EventCard from './EventCard'

const now = new Date('2030-01-01T10:00:00Z')
const baseEvent = {
  id: 1,
  eventCode: 'ROCK-1',
  name: 'Rock Night',
  venue: 'City Arena',
  category: 'concert',
  eventDateTime: '2030-02-01T10:00:00Z',
  ticketPrice: 49.5,
  seatsAvailable: 12,
}

describe('EventCard', () => {
  it('shows the event details', () => {
    render(<EventCard event={baseEvent} now={now} onBook={() => {}} />)

    expect(screen.getByRole('heading', { name: 'Rock Night' })).toBeInTheDocument()
    expect(screen.getByText('City Arena')).toBeInTheDocument()
    expect(screen.getByText('concert')).toBeInTheDocument()
    expect(screen.getByText(/49\.50/)).toBeInTheDocument()
    expect(screen.getByText(/12 seats left/)).toBeInTheDocument()
  })

  it('lets the user start booking when seats are available', async () => {
    const onBook = vi.fn()
    render(<EventCard event={baseEvent} now={now} onBook={onBook} />)

    const button = screen.getByRole('button', { name: 'Book' })
    expect(button).toBeEnabled()
    await userEvent.click(button)

    expect(onBook).toHaveBeenCalledWith(baseEvent)
  })

  it('disables the Book button when the event is sold out', () => {
    render(<EventCard event={{ ...baseEvent, seatsAvailable: 0 }} now={now} onBook={() => {}} />)

    expect(screen.getByRole('button', { name: 'Sold out' })).toBeDisabled()
  })

  it('disables the Book button when the event has already started', () => {
    const started = { ...baseEvent, eventDateTime: '2029-12-31T10:00:00Z' }
    render(<EventCard event={started} now={now} onBook={() => {}} />)

    expect(screen.getByRole('button', { name: 'Event started' })).toBeDisabled()
  })

  it('uses singular wording for a single seat', () => {
    render(<EventCard event={{ ...baseEvent, seatsAvailable: 1 }} now={now} onBook={() => {}} />)

    expect(screen.getByText(/1 seat left/)).toBeInTheDocument()
  })
})
