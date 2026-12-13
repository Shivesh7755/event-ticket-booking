import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '../lib/api'
import { apiError, renderPage } from '../test/render'
import RegisterPage from './RegisterPage'

vi.mock('../lib/api', () => ({ api: { register: vi.fn(), setUnauthorizedHandler: vi.fn() } }))

function renderRegister() {
  return renderPage(<RegisterPage />, { path: '/register', extraRoutes: [['/', <p key="home">Home page</p>]] })
}

async function fillForm() {
  await userEvent.type(screen.getByLabelText('Name'), 'Alice')
  await userEvent.type(screen.getByLabelText('Email'), 'alice@example.com')
  await userEvent.type(screen.getByLabelText('Password'), 'Secret123')
  await userEvent.click(screen.getByRole('button', { name: 'Create account' }))
}

describe('RegisterPage', () => {
  beforeEach(() => vi.clearAllMocks())

  it('registers and goes to the home page', async () => {
    api.register.mockResolvedValue({ token: 'jwt', user: { id: 1, name: 'Alice', role: 'USER' } })
    renderRegister()

    await fillForm()

    expect(api.register).toHaveBeenCalledWith('Alice', 'alice@example.com', 'Secret123')
    expect(await screen.findByText('Home page')).toBeInTheDocument()
  })

  it('shows validation messages next to the fields', async () => {
    api.register.mockRejectedValue(
      apiError('Validation failed', 400, { email: 'must be a well-formed email address' }),
    )
    renderRegister()

    await fillForm()

    expect(await screen.findByText('must be a well-formed email address')).toBeInTheDocument()
  })

  it('shows a message when the email is already registered', async () => {
    api.register.mockRejectedValue(apiError('An account with this email already exists', 409))
    renderRegister()

    await fillForm()

    expect(await screen.findByRole('alert')).toHaveTextContent('An account with this email already exists')
  })
})
