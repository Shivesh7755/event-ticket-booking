import { useCallback, useEffect, useState } from 'react'
import AddSeatsDialog from '../components/AddSeatsDialog'
import ConfirmDialog from '../components/ConfirmDialog'
import EventFormDialog from '../components/EventFormDialog'
import Notice from '../components/Notice'
import { api } from '../lib/api'
import { formatDateTime, formatMoney } from '../lib/format'

/** Administrator tools: add, edit and delete events, and add seats. */
export default function AdminPage() {
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  // which dialog is open: { type: 'create' | 'edit' | 'seats' | 'delete', event? }
  const [dialog, setDialog] = useState(null)
  const [dialogError, setDialogError] = useState('')
  const [fieldErrors, setFieldErrors] = useState({})
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setError('')
    try {
      setEvents(await api.searchEvents({})) // no filters = every event, including past ones
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const open = (type, event) => {
    setDialogError('')
    setFieldErrors({})
    setDialog({ type, event })
  }

  /** Runs an API call for the open dialog: on success closes it, shows a message and reloads. */
  const run = async (action, successMessage) => {
    setBusy(true)
    setDialogError('')
    setFieldErrors({})
    try {
      await action()
      setNotice(successMessage)
      setDialog(null)
      await load()
    } catch (err) {
      setDialogError(err.message)
      setFieldErrors(err.fieldErrors ?? {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="mx-auto max-w-6xl px-4 py-8">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-3xl font-extrabold text-slate-900">Manage events</h1>
          <p className="text-sm text-slate-600">Add events, change their details, add seats or remove them.</p>
        </div>
        <button type="button" className="btn-primary" onClick={() => open('create')}>Add event</button>
      </div>

      {notice && <Notice onDismiss={() => setNotice('')}>{notice}</Notice>}
      {error && <Notice kind="error">{error}</Notice>}

      {loading ? (
        <p className="py-16 text-center text-slate-500" aria-busy="true">Loading events...</p>
      ) : (
        <div className="overflow-x-auto rounded-2xl bg-white shadow-card ring-1 ring-slate-200/70">
          <table className="w-full min-w-[760px] text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-4 py-3">Code</th>
                <th className="px-4 py-3">Event</th>
                <th className="px-4 py-3">Date</th>
                <th className="px-4 py-3">Price</th>
                <th className="px-4 py-3">Seats</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {events.map((event) => (
                <tr key={event.id} className="hover:bg-slate-50/60">
                  <td className="px-4 py-3 font-mono text-xs font-semibold text-slate-700">{event.eventCode}</td>
                  <td className="px-4 py-3">
                    <p className="font-semibold text-slate-900">{event.name}</p>
                    <p className="text-xs text-slate-500">{event.venue} &middot; <span className="capitalize">{event.category}</span></p>
                  </td>
                  <td className="px-4 py-3 text-slate-600">{formatDateTime(event.eventDateTime)}</td>
                  <td className="px-4 py-3 text-slate-600">{formatMoney(event.ticketPrice)}</td>
                  <td className="px-4 py-3 font-semibold text-slate-700">{event.seatsAvailable}</td>
                  <td className="px-4 py-3">
                    <div className="flex justify-end gap-2">
                      <button type="button" className="btn-secondary !px-3 !py-1.5" aria-label={`Edit ${event.eventCode}`} onClick={() => open('edit', event)}>Edit</button>
                      <button type="button" className="btn-secondary !px-3 !py-1.5" aria-label={`Add seats ${event.eventCode}`} onClick={() => open('seats', event)}>+ Seats</button>
                      <button type="button" className="btn-secondary !px-3 !py-1.5 !text-rose-600" aria-label={`Delete ${event.eventCode}`} onClick={() => open('delete', event)}>Delete</button>
                    </div>
                  </td>
                </tr>
              ))}
              {events.length === 0 && (
                <tr>
                  <td colSpan="6" className="px-4 py-12 text-center text-slate-500">No events yet. Add the first one.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}

      {dialog?.type === 'create' && (
        <EventFormDialog
          error={dialogError} fieldErrors={fieldErrors} busy={busy}
          onSubmit={(body) => run(() => api.createEvent(body), 'Event created.')}
          onClose={() => setDialog(null)}
        />
      )}
      {dialog?.type === 'edit' && (
        <EventFormDialog
          event={dialog.event} error={dialogError} fieldErrors={fieldErrors} busy={busy}
          onSubmit={(body) => run(() => api.updateEvent(dialog.event.id, body), 'Event updated.')}
          onClose={() => setDialog(null)}
        />
      )}
      {dialog?.type === 'seats' && (
        <AddSeatsDialog
          event={dialog.event} error={dialogError} busy={busy}
          onConfirm={(seats) => run(() => api.addSeats(dialog.event.id, seats), `${seats} seats added to ${dialog.event.eventCode}.`)}
          onClose={() => setDialog(null)}
        />
      )}
      {dialog?.type === 'delete' && (
        <ConfirmDialog
          title="Delete this event?"
          message={`${dialog.event.name} (${dialog.event.eventCode}) will be removed permanently. Events that already have bookings cannot be deleted.`}
          confirmLabel="Delete event" cancelLabel="Keep event" danger busy={busy} error={dialogError}
          onConfirm={() => run(() => api.deleteEvent(dialog.event.id), 'Event deleted.')}
          onClose={() => setDialog(null)}
        />
      )}
    </main>
  )
}
