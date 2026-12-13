import { render } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthProvider } from '../context/AuthContext'

const ROUTER_FUTURE = { v7_startTransition: true, v7_relativeSplatPath: true }

/** Renders a page inside a router and the auth provider, like the real app does. */
export function renderPage(element, { path = '/', extraRoutes = [] } = {}) {
  return render(
    <MemoryRouter initialEntries={[path]} future={ROUTER_FUTURE}>
      <AuthProvider>
        <Routes>
          <Route path={path} element={element} />
          {extraRoutes.map(([routePath, routeElement]) => (
            <Route key={routePath} path={routePath} element={routeElement} />
          ))}
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
}

export const apiError = (message, status = 400, fieldErrors = {}) =>
  Object.assign(new Error(message), { name: 'ApiError', status, fieldErrors })
