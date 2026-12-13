/**
 * Decides what the "Book" button on an event card should do.
 * Rule from the assessment: disabled if the event is sold out or has already started.
 */
export function bookingState(event, now = new Date()) {
  if (new Date(event.eventDateTime) <= now) return { canBook: false, label: 'Event started' }
  if (event.seatsAvailable <= 0) return { canBook: false, label: 'Sold out' }
  return { canBook: true, label: 'Book' }
}
