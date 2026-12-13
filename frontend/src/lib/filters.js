// Turns what the user typed in the search form into the query the API expects.
export const EMPTY_FILTERS = { name: '', venue: '', category: '', from: '', to: '', minPrice: '', maxPrice: '' }

const clean = (value) => String(value ?? '').trim()

export function hasActiveFilters(filters) {
  return Object.values(filters).some((value) => clean(value) !== '')
}

/** Only fields with a value are sent. Dates become whole days in the user's own time zone. */
export function buildSearchParams(filters) {
  const params = {}
  ;['name', 'venue', 'category', 'minPrice', 'maxPrice'].forEach((key) => {
    if (clean(filters[key])) params[key] = clean(filters[key])
  })
  if (clean(filters.from)) params.from = new Date(`${clean(filters.from)}T00:00:00`).toISOString()
  if (clean(filters.to)) params.to = new Date(`${clean(filters.to)}T23:59:59.999`).toISOString()
  return params
}
