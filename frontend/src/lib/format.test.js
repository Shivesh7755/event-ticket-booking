import { describe, expect, it } from 'vitest'
import { formatDateTime, formatMoney, toInstantString, toLocalInputValue } from './format'

describe('formatMoney', () => {
  it('formats numbers as currency with two decimals', () => {
    expect(formatMoney(1500)).toContain('1,500.00')
  })

  it('accepts decimal strings', () => {
    expect(formatMoney('49.5')).toContain('49.50')
  })

  it('shows a dash for missing values', () => {
    expect(formatMoney(null)).toBe('-')
  })
})

describe('formatDateTime', () => {
  it('formats an ISO instant for display', () => {
    expect(formatDateTime('2030-06-10T12:00:00Z')).toContain('2030')
  })

  it('shows a dash for missing values', () => {
    expect(formatDateTime(undefined)).toBe('-')
  })
})

describe('datetime-local helpers', () => {
  it('round-trips an instant through the form input format', () => {
    const iso = '2030-06-10T12:30:00.000Z'
    expect(toInstantString(toLocalInputValue(iso))).toBe(iso)
  })

  it('produces the yyyy-MM-ddTHH:mm shape that <input type="datetime-local"> needs', () => {
    expect(toLocalInputValue('2030-06-10T12:30:00Z')).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/)
  })

  it('returns an empty string for an empty input', () => {
    expect(toInstantString('')).toBe('')
  })
})
