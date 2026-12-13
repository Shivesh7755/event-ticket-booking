import { useCallback, useEffect, useState } from 'react'
import ConfirmDialog from '../components/ConfirmDialog'
import Notice from '../components/Notice'
import { api } from '../lib/api'
import { formatDateTime, formatMoney } from '../lib/format'

const STATUS = {
  CONFIRMED: { label: 'Confirmed', style: 'bg-emerald-100 text-emerald-700' },
  CANCELLED: { label: 'Cancelled', style: 'bg-slate-200 text-slate-600' },
}

/** The logged-in user's bookings. The Cancel button appears only when the API says it is still allowed. */
export default function MyBookingsPage() {
  const [bookings, setBookings] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [target, setTarget] = useState(null) // booking about to be cancelled
  const [cancelError, setCancelError] = useState('')
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    setError('')
    try {
      setBookings(await api.myBookings())
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const confirmCancel = async () => {
    setBusy(true)
    setCancelError('')
    try {
      await api.cancelBooking(target.id)
      setNotice(`Booking cancelled. ${target.tickets} ${target.tickets === 1 ? 'ticket was' : 'tickets were'} released for ${target.eventName}.`)
      setTarget(null)
      await load()
    } catch (err) {
      setCancelError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="mx-auto max-w-4xl px-4 py-8">
      <h1 className="mb-6 text-3xl font-extrabold text-slate-900">My Bookings</h1>

      {notice && <Notice onDismiss={() => setNotice('')}>{notice}</Notice>}
      {error && <Notice kind="error">{error}</Notice>}

      {loading ? (
        <p className="py-16 text-center text-slate-500" aria-busy="true">Loading your bookings...</p>
      ) : bookings.length === 0 && !error ? (
        <div className="rounded-2xl border-2 border-dashed border-slate-300 py-16 text-center">
          <p className="text-lg font-semibold text-slate-700">You have no bookings yet</p>
          <p className="text-sm text-slate-500">Head to the events page and book your first tickets.</p>
        </div>
      ) : (
        <ul className="space-y-4">
          {bookings.map((b) => {
            const status = STATUS[b.status]
            return (
              <li key={b.id} className="flex flex-col gap-4 rounded-2xl bg-white p-5 shadow-card ring-1 ring-slate-200/70 sm:flex-row sm:items-center sm:justify-between">
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <h2 className="text-lg font-bold text-slate-900">{b.eventName}</h2>
                    <span data-status className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${status.style}`}>{status.label}</span>
                  </div>
                  <p className="text-sm text-slate-600">{b.venue} &middot; {formatDateTime(b.eventDateTime)}</p>
                  <p className="text-sm text-slate-600">
                    {b.tickets} {b.tickets === 1 ? 'ticket' : 'tickets'} &middot; Total {formatMoney(b.totalPrice)}
                  </p>
                  <p className="text-xs text-slate-400">Booked {formatDateTime(b.bookedAt)} &middot; {b.eventCode}</p>
                </div>
                {b.cancellable && (
                  <button
                    type="button"
                    className="btn-secondary !text-rose-600"
                    aria-label={`Cancel booking ${b.eventName}`}
                    onClick={() => { setCancelError(''); setTarget(b) }}
                  >
                    Cancel
                  </button>
                )}
              </li>
            )
          })}
        </ul>
      )}

      {target && (
        <ConfirmDialog
          title="Cancel this booking?"
          message={`${target.tickets} ${target.tickets === 1 ? 'ticket' : 'tickets'} for ${target.eventName} will be released.`}
          confirmLabel="Yes, cancel booking"
          cancelLabel="Keep booking"
          danger
          busy={busy}
          error={cancelError}
          onConfirm={confirmCancel}
          onClose={() => setTarget(null)}
        />
      )}
    </main>
  )
}
