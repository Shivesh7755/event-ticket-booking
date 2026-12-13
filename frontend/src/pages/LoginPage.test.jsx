import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '../lib/api'
import { apiError, renderPage } from '../test/render'
import LoginPage from './LoginPage'

vi.mock('../lib/api', () => ({ api: { login: vi.fn(), setUnauthorizedHandler: vi.fn() } }))

const user = { id: 1, name: 'Alice', email: 'alice@example.com', role: 'USER' }

function renderLogin() {
  return renderPage(<LoginPage />, { path: '/login', extraRoutes: [['/', <p key="home">Home page</p>]] })
}

describe('LoginPage', () => {
  beforeEach(() => vi.clearAllMocks())

  it('logs in and goes to the home page', async () => {
    api.login.mockResolvedValue({ token: 'jwt', user })
    renderLogin()

    await userEvent.type(screen.getByLabelText('Email'), 'alice@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'Secret123')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(api.login).toHaveBeenCalledWith('alice@example.com', 'Secret123')
    expect(await screen.findByText('Home page')).toBeInTheDocument()
    expect(JSON.parse(localStorage.getItem('ticketbooking.session')).token).toBe('jwt')
  })

  it('shows the server message when the credentials are wrong', async () => {
    api.login.mockRejectedValue(apiError('Invalid email or password', 401))
    renderLogin()

    await userEvent.type(screen.getByLabelText('Email'), 'alice@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong-pass')
    await userEvent.click(screen.getByRole('button', { name: 'Log in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password')
    expect(screen.queryByText('Home page')).not.toBeInTheDocument()
  })

  it('links to the registration page', () => {
    renderLogin()

    expect(screen.getByRole('link', { name: /create an account/i })).toHaveAttribute('href', '/register')
  })
})
