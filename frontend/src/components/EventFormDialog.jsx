import { useState } from 'react'
import { toInstantString, toLocalInputValue } from '../lib/format'
import Modal from './Modal'

const CATEGORY_SUGGESTIONS = ['concert', 'conference', 'sports', 'theatre']

/**
 * Admin form to add or edit an event.
 * When editing, the seat count is not part of the form: use "Add seats" to change it safely.
 */
export default function EventFormDialog({ event, error, fieldErrors = {}, busy = false, onSubmit, onClose }) {
  const editing = Boolean(event)
  const [form, setForm] = useState({
    eventCode: event?.eventCode ?? '',
    name: event?.name ?? '',
    venue: event?.venue ?? '',
    category: event?.category ?? '',
    eventDateTime: toLocalInputValue(event?.eventDateTime),
    ticketPrice: event ? String(event.ticketPrice) : '',
    seatsAvailable: '',
  })
  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }))

  const submit = (e) => {
    e.preventDefault()
    const body = {
      eventCode: form.eventCode.trim(),
      name: form.name.trim(),
      venue: form.venue.trim(),
      category: form.category.trim(),
      eventDateTime: toInstantString(form.eventDateTime),
      ticketPrice: Number(form.ticketPrice),
    }
    if (!editing) body.seatsAvailable = Number(form.seatsAvailable)
    onSubmit(body)
  }

  const field = (id, label, props = {}) => (
    <div>
      <label htmlFor={id} className="label">{label}</label>
      <input id={id} required className="input" value={form[id]} onChange={set(id)} {...props} />
      {fieldErrors[id] && <p className="field-error">{fieldErrors[id]}</p>}
    </div>
  )

  return (
    <Modal title={editing ? `Edit ${event.eventCode}` : 'Add event'} onClose={onClose}>
      <form onSubmit={submit} className="space-y-4">
        {field('eventCode', 'Event code', { maxLength: 50, placeholder: 'e.g. ROCK-2027' })}
        {field('name', 'Name', { maxLength: 200 })}
        {field('venue', 'Venue', { maxLength: 200 })}
        <div>
          <label htmlFor="category" className="label">Category</label>
          <input id="category" required list="category-suggestions" maxLength={50} className="input"
                 value={form.category} onChange={set('category')} />
          <datalist id="category-suggestions">
            {CATEGORY_SUGGESTIONS.map((c) => <option key={c} value={c} />)}
          </datalist>
          {fieldErrors.category && <p className="field-error">{fieldErrors.category}</p>}
        </div>
        {field('eventDateTime', 'Date and time', { type: 'datetime-local' })}
        <div className="grid grid-cols-2 gap-4">
          {field('ticketPrice', 'Ticket price', { type: 'number', min: '0', step: '0.01' })}
          {!editing && field('seatsAvailable', 'Seats available', { type: 'number', min: '0', step: '1' })}
        </div>

        {error && Object.keys(fieldErrors).length === 0 && (
          <p role="alert" className="rounded-xl bg-rose-50 px-3 py-2 text-sm font-medium text-rose-700">{error}</p>
        )}

        <div className="flex justify-end gap-3 pt-2">
          <button type="button" className="btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn-primary" disabled={busy}>
            {editing ? 'Save changes' : 'Create event'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
