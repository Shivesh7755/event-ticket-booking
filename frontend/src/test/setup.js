import '@testing-library/jest-dom/vitest'
import { afterEach } from 'vitest'
import { cleanup } from '@testing-library/react'

// Unmount rendered components between tests so they cannot affect each other.
afterEach(() => {
  cleanup()
  localStorage.clear()
})
