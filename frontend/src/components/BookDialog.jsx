import { useState } from 'react'
import { formatMoney } from '../lib/format'
import Modal from './Modal'

/** Lets the user choose how many tickets to book (1 up to the seats left) and shows the total. */
export default function BookDialog({ event, error, busy = false, onConfirm, onClose }) {
  const max = event.seatsAvailable
  const [tickets, setTickets] = useState(1)

  return (
    <Modal title={`Book tickets - ${event.name}`} onClose={onClose}>
      <p className="mb-5 text-sm text-slate-600">
        {formatMoney(event.ticketPrice)} per ticket &middot; {max} {max === 1 ? 'seat' : 'seats'} left
      </p>

      <div className="mb-5 flex items-center justify-between rounded-xl bg-slate-50 p-3">
        <span className="text-sm font-medium text-slate-700">Tickets</span>
        <div className="flex items-center gap-3">
          <button
            type="button"
            aria-label="Decrease tickets"
            className="btn-secondary h-9 w-9 !p-0 text-lg"
            disabled={tickets <= 1}
            onClick={() => setTickets((t) => t - 1)}
          >
            -
          </button>
          <output aria-label="Number of tickets" className="w-8 text-center text-lg font-bold">
            {tickets}
          </output>
          <button
            type="button"
            aria-label="Increase tickets"
            className="btn-secondary h-9 w-9 !p-0 text-lg"
            disabled={tickets >= max}
            onClick={() => setTickets((t) => t + 1)}
          >
            +
          </button>
        </div>
      </div>

      <div className="mb-5 flex items-center justify-between border-t border-slate-100 pt-4">
        <span className="text-sm text-slate-600">Total</span>
        <span data-testid="total-price" className="text-2xl font-extrabold text-slate-900">
          {formatMoney(Number(event.ticketPrice) * tickets)}
        </span>
      </div>

      {error && (
        <p role="alert" className="mb-4 rounded-xl bg-rose-50 px-3 py-2 text-sm font-medium text-rose-700">
          {error}
        </p>
      )}

      <div className="flex justify-end gap-3">
        <button type="button" className="btn-secondary" onClick={onClose}>
          Cancel
        </button>
        <button type="button" className="btn-primary" disabled={busy} onClick={() => onConfirm(tickets)}>
          Confirm booking
        </button>
      </div>
    </Modal>
  )
}
