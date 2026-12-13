import { bookingState } from '../lib/eventState'
import { formatDateTime, formatMoney } from '../lib/format'

const CATEGORY_STYLES = {
  concert: 'bg-fuchsia-100 text-fuchsia-700',
  conference: 'bg-sky-100 text-sky-700',
  sports: 'bg-emerald-100 text-emerald-700',
  theatre: 'bg-amber-100 text-amber-700',
}

/** One event on the dashboard. The Book button follows the rule in lib/eventState. */
export default function EventCard({ event, onBook, now = new Date() }) {
  const state = bookingState(event, now)
  const badge = CATEGORY_STYLES[event.category?.toLowerCase()] ?? 'bg-slate-100 text-slate-700'
  const seats = event.seatsAvailable

  return (
    <article className="flex flex-col overflow-hidden rounded-2xl bg-white shadow-card ring-1 ring-slate-200/70">
      <div className="h-1.5 bg-gradient-to-r from-indigo-500 via-violet-500 to-fuchsia-500" />
      <div className="flex flex-1 flex-col gap-3 p-5">
        <div className="flex items-start justify-between gap-3">
          <span className={`rounded-full px-2.5 py-1 text-xs font-semibold capitalize ${badge}`}>
            {event.category}
          </span>
          <span className="text-xs font-medium text-slate-400">{event.eventCode}</span>
        </div>

        <h3 className="text-lg font-bold leading-snug text-slate-900">{event.name}</h3>

        <dl className="space-y-1 text-sm text-slate-600">
          <div className="flex gap-2">
            <dt className="sr-only">Venue</dt>
            <dd>{event.venue}</dd>
          </div>
          <div className="flex gap-2">
            <dt className="sr-only">Date</dt>
            <dd>{formatDateTime(event.eventDateTime)}</dd>
          </div>
        </dl>

        <div className="mt-auto flex items-end justify-between pt-2">
          <div>
            <p className="text-xl font-extrabold text-slate-900">{formatMoney(event.ticketPrice)}</p>
            <p className={`text-xs font-medium ${seats > 0 && seats <= 10 ? 'text-amber-600' : 'text-slate-500'}`}>
              {seats} {seats === 1 ? 'seat' : 'seats'} left
            </p>
          </div>
          <button
            type="button"
            className="btn-primary"
            disabled={!state.canBook}
            onClick={() => onBook(event)}
          >
            {state.label}
          </button>
        </div>
      </div>
    </article>
  )
}
