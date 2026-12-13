import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import BookDialog from './BookDialog'

const event = { id: 1, name: 'Rock Night', ticketPrice: 25, seatsAvailable: 3 }

describe('BookDialog', () => {
  it('starts with one ticket and shows the total price', () => {
    render(<BookDialog event={event} onConfirm={() => {}} onClose={() => {}} />)

    expect(screen.getByLabelText('Number of tickets')).toHaveTextContent('1')
    expect(screen.getByTestId('total-price')).toHaveTextContent('25.00')
  })

  it('updates the total when the ticket count changes', async () => {
    render(<BookDialog event={event} onConfirm={() => {}} onClose={() => {}} />)

    await userEvent.click(screen.getByRole('button', { name: 'Increase tickets' }))
    await userEvent.click(screen.getByRole('button', { name: 'Increase tickets' }))

    expect(screen.getByLabelText('Number of tickets')).toHaveTextContent('3')
    expect(screen.getByTestId('total-price')).toHaveTextContent('75.00')
  })

  it('cannot go above the seats available or below one', async () => {
    render(<BookDialog event={event} onConfirm={() => {}} onClose={() => {}} />)

    expect(screen.getByRole('button', { name: 'Decrease tickets' })).toBeDisabled()
    await userEvent.click(screen.getByRole('button', { name: 'Increase tickets' }))
    await userEvent.click(screen.getByRole('button', { name: 'Increase tickets' }))

    expect(screen.getByRole('button', { name: 'Increase tickets' })).toBeDisabled()
  })

  it('confirms with the chosen number of tickets', async () => {
    const onConfirm = vi.fn()
    render(<BookDialog event={event} onConfirm={onConfirm} onClose={() => {}} />)

    await userEvent.click(screen.getByRole('button', { name: 'Increase tickets' }))
    await userEvent.click(screen.getByRole('button', { name: 'Confirm booking' }))

    expect(onConfirm).toHaveBeenCalledWith(2)
  })

  it('shows an error message from the server', () => {
    render(<BookDialog event={event} error="Only 1 seats are available" onConfirm={() => {}} onClose={() => {}} />)

    expect(screen.getByRole('alert')).toHaveTextContent('Only 1 seats are available')
  })

  it('closes without booking when cancelled', async () => {
    const onClose = vi.fn()
    const onConfirm = vi.fn()
    render(<BookDialog event={event} onConfirm={onConfirm} onClose={onClose} />)

    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(onClose).toHaveBeenCalled()
    expect(onConfirm).not.toHaveBeenCalled()
  })
})
