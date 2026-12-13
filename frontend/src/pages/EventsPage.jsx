import { useCallback, useEffect, useState } from 'react'
import BookDialog from '../components/BookDialog'
import EventCard from '../components/EventCard'
import Notice from '../components/Notice'
import { api } from '../lib/api'
import { buildSearchParams, EMPTY_FILTERS, hasActiveFilters } from '../lib/filters'

const CATEGORIES = ['concert', 'conference', 'sports', 'theatre']

/** Dashboard: all upcoming events, search/filter form and the booking dialog. */
export default function EventsPage() {
  const [filters, setFilters] = useState(EMPTY_FILTERS) // what is typed in the form
  const [applied, setApplied] = useState(EMPTY_FILTERS) // what the list currently shows
  const [events, setEvents] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')
  const [target, setTarget] = useState(null) // event being booked
  const [bookError, setBookError] = useState('')
  const [booking, setBooking] = useState(false)

  const load = useCallback(async (activeFilters) => {
    setLoading(true)
    setError('')
    try {
      const data = hasActiveFilters(activeFilters)
        ? await api.searchEvents(buildSearchParams(activeFilters))
        : await api.listEvents()
      setEvents(data)
    } catch (err) {
      setError(err.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load(EMPTY_FILTERS)
  }, [load])

  const set = (key) => (e) => setFilters((f) => ({ ...f, [key]: e.target.value }))

  const search = (e) => {
    e.preventDefault()
    setApplied(filters)
    load(filters)
  }

  const clear = () => {
    setFilters(EMPTY_FILTERS)
    setApplied(EMPTY_FILTERS)
    load(EMPTY_FILTERS)
  }

  const openBooking = (event) => {
    setBookError('')
    setTarget(event)
  }

  const confirmBooking = async (tickets) => {
    setBooking(true)
    setBookError('')
    try {
      await api.bookEvent(target.id, tickets)
      setNotice(`Booking confirmed: ${tickets} ${tickets === 1 ? 'ticket' : 'tickets'} for ${target.name}.`)
      setTarget(null)
      await load(applied)
    } catch (err) {
      setBookError(err.message)
      if (err.status === 409) load(applied) // seats changed meanwhile: show fresh numbers
    } finally {
      setBooking(false)
    }
  }

  return (
    <main className="mx-auto max-w-6xl px-4 py-8">
      <section className="mb-8 rounded-3xl bg-gradient-to-br from-indigo-600 via-violet-600 to-fuchsia-600 px-6 py-8 text-white shadow-card sm:px-10">
        <h1 className="text-3xl font-extrabold sm:text-4xl">Upcoming events</h1>
        <p className="mt-2 max-w-xl text-indigo-100">Find something worth leaving the house for, then book it in a few clicks.</p>
      </section>

      <form onSubmit={search} className="mb-8 rounded-2xl bg-white p-5 shadow-card ring-1 ring-slate-200/70" aria-label="Search events">
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <div>
            <label htmlFor="f-name" className="label">Event name</label>
            <input id="f-name" className="input" placeholder="e.g. Rock Night" value={filters.name} onChange={set('name')} />
          </div>
          <div>
            <label htmlFor="f-venue" className="label">Venue</label>
            <input id="f-venue" className="input" value={filters.venue} onChange={set('venue')} />
          </div>
          <div>
            <label htmlFor="f-category" className="label">Category</label>
            <select id="f-category" className="input capitalize" value={filters.category} onChange={set('category')}>
              <option value="">All categories</option>
              {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="f-min" className="label">Min price</label>
              <input id="f-min" type="number" min="0" className="input" value={filters.minPrice} onChange={set('minPrice')} />
            </div>
            <div>
              <label htmlFor="f-max" className="label">Max price</label>
              <input id="f-max" type="number" min="0" className="input" value={filters.maxPrice} onChange={set('maxPrice')} />
            </div>
          </div>
          <div>
            <label htmlFor="f-from" className="label">From date</label>
            <input id="f-from" type="date" className="input" value={filters.from} onChange={set('from')} />
          </div>
          <div>
            <label htmlFor="f-to" className="label">To date</label>
            <input id="f-to" type="date" className="input" value={filters.to} onChange={set('to')} />
          </div>
          <div className="flex items-end gap-3 sm:col-span-2">
            <button type="submit" className="btn-primary">Search</button>
            <button type="button" className="btn-secondary" onClick={clear}>Clear</button>
          </div>
        </div>
      </form>

      {notice && <Notice onDismiss={() => setNotice('')}>{notice}</Notice>}
      {error && <Notice kind="error">{error}</Notice>}

      {loading && events.length === 0 ? (
        <p className="py-16 text-center text-slate-500" aria-busy="true">Loading events...</p>
      ) : events.length === 0 && !error ? (
        <div className="rounded-2xl border-2 border-dashed border-slate-300 py-16 text-center">
          <p className="text-lg font-semibold text-slate-700">No events found</p>
          <p className="text-sm text-slate-500">Try different filters, or check back soon.</p>
        </div>
      ) : (
        <div className="grid gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {events.map((event) => (
            <EventCard key={event.id} event={event} onBook={openBooking} />
          ))}
        </div>
      )}

      {target && (
        <BookDialog event={target} error={bookError} busy={booking} onConfirm={confirmBooking} onClose={() => setTarget(null)} />
      )}
    </main>
  )
}
