import { describe, expect, it } from 'vitest'
import { buildSearchParams, hasActiveFilters } from './filters'

describe('buildSearchParams', () => {
  it('drops empty fields and trims text', () => {
    expect(buildSearchParams({ name: '  rock ', venue: '', category: '', from: '', to: '', minPrice: '', maxPrice: '' }))
      .toEqual({ name: 'rock' })
  })

  it('turns the chosen dates into whole-day instants in the user time zone', () => {
    const params = buildSearchParams({ from: '2030-06-10', to: '2030-06-12' })

    expect(params.from).toBe(new Date('2030-06-10T00:00:00').toISOString())
    expect(params.to).toBe(new Date('2030-06-12T23:59:59.999').toISOString())
  })

  it('passes price limits through', () => {
    expect(buildSearchParams({ minPrice: '10', maxPrice: '99.5' })).toEqual({ minPrice: '10', maxPrice: '99.5' })
  })
})

describe('hasActiveFilters', () => {
  it('is false when every field is blank', () => {
    expect(hasActiveFilters({ name: '', venue: ' ', category: '' })).toBe(false)
  })

  it('is true when any field has a value', () => {
    expect(hasActiveFilters({ name: '', category: 'sports' })).toBe(true)
  })
})
