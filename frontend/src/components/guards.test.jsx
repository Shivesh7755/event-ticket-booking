import { screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { session } from '../lib/session'
import { renderPage } from '../test/render'
import RequireAdmin from './RequireAdmin'
import RequireAuth from './RequireAuth'

vi.mock('../lib/api', () => ({ api: { setUnauthorizedHandler: vi.fn() } }))

const login = (role) => session.save({ token: 't', user: { id: 1, name: 'Sam', email: 's@x.com', role } })
const loginPage = ['/login', <p key="l">Login page</p>]

describe('RequireAuth', () => {
  it('sends logged-out visitors to the login page', () => {
    renderPage(<RequireAuth><p>Secret</p></RequireAuth>, { path: '/private', extraRoutes: [loginPage] })

    expect(screen.getByText('Login page')).toBeInTheDocument()
    expect(screen.queryByText('Secret')).not.toBeInTheDocument()
  })

  it('shows the page to logged-in users', () => {
    login('USER')
    renderPage(<RequireAuth><p>Secret</p></RequireAuth>, { path: '/private', extraRoutes: [loginPage] })

    expect(screen.getByText('Secret')).toBeInTheDocument()
  })
})

describe('RequireAdmin', () => {
  it('sends logged-out visitors to the login page', () => {
    renderPage(<RequireAdmin><p>Admin area</p></RequireAdmin>, { path: '/admin', extraRoutes: [loginPage] })

    expect(screen.getByText('Login page')).toBeInTheDocument()
  })

  it('blocks normal users', () => {
    login('USER')
    renderPage(<RequireAdmin><p>Admin area</p></RequireAdmin>, { path: '/admin', extraRoutes: [loginPage] })

    expect(screen.getByRole('alert')).toHaveTextContent(/administrator access required/i)
    expect(screen.queryByText('Admin area')).not.toBeInTheDocument()
  })

  it('lets administrators in', () => {
    login('ADMIN')
    renderPage(<RequireAdmin><p>Admin area</p></RequireAdmin>, { path: '/admin', extraRoutes: [loginPage] })

    expect(screen.getByText('Admin area')).toBeInTheDocument()
  })
})
