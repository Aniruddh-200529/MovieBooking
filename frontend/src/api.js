const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

export async function authenticate(mode, payload) {
  const response = await fetch(`${API_URL}/auth/${mode}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Something went wrong. Please try again.')
  return result
}

export async function getCurrentUser(token) {
  const response = await fetch(`${API_URL}/users/me`, { headers: { Authorization: `Bearer ${token}` } })
  if (!response.ok) throw new Error('Your session has expired.')
  return response.json()
}
