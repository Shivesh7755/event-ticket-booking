import { useState } from 'react'
import Modal from './Modal'

/** Admin: add more seats to an event. */
export default function AddSeatsDialog({ event, error, busy = false, onConfirm, onClose }) {
  const [seats, setSeats] = useState('')

  const submit = (e) => {
    e.preventDefault()
    onConfirm(Number(seats))
  }

  return (
    <Modal title={`Add seats - ${event.name}`} onClose={onClose}>
      <form onSubmit={submit}>
        <p className="mb-4 text-sm text-slate-600">Currently {event.seatsAvailable} seats available.</p>
        <label htmlFor="seats-to-add" className="label">Seats to add</label>
        <input
          id="seats-to-add"
          type="number"
          min="1"
          step="1"
          required
          className="input mb-4"
          value={seats}
          onChange={(e) => setSeats(e.target.value)}
        />
        {error && (
          <p role="alert" className="mb-4 rounded-xl bg-rose-50 px-3 py-2 text-sm font-medium text-rose-700">{error}</p>
        )}
        <div className="flex justify-end gap-3">
          <button type="button" className="btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn-primary" disabled={busy}>Add seats</button>
        </div>
      </form>
    </Modal>
  )
}
