// Keeps the logged-in user and JWT in the browser (localStorage) so a page refresh does not log you out.
// Every access is wrapped in try/catch because storage can be blocked (private mode, disabled cookies).
const KEY = 'ticketbooking.session'

export const session = {
  load() {
    try {
      const raw = localStorage.getItem(KEY)
      return raw ? JSON.parse(raw) : null
    } catch {
      return null
    }
  },
  save(value) {
    try {
      localStorage.setItem(KEY, JSON.stringify(value))
    } catch {
      /* storage unavailable: the user simply has to log in again after a refresh */
    }
  },
  clear() {
    try {
      localStorage.removeItem(KEY)
    } catch {
      /* ignore */
    }
  },
  getToken() {
    return this.load()?.token ?? null
  },
}
