const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

export async function getMovies(filters = {}) {
  const query = new URLSearchParams(Object.entries(filters).filter(([, value]) => value))
  const response = await fetch(`${API_URL}/movies${query.size ? `?${query}` : ''}`)
  if (!response.ok) throw new Error('Movie listings are temporarily unavailable.')
  return response.json()
}

export async function getTheatres() {
  const response = await fetch(`${API_URL}/theatres`)
  if (!response.ok) throw new Error('Theatre listings are temporarily unavailable.')
  return response.json()
}

export async function getShows(movieId) {
  const response = await fetch(`${API_URL}/shows?movieId=${encodeURIComponent(movieId)}`)
  if (!response.ok) throw new Error('Showtimes are temporarily unavailable.')
  return response.json()
}

export async function getShowSeats(showId, token) {
  const response = await fetch(`${API_URL}/shows/${showId}/seats`, { headers: token ? { Authorization: `Bearer ${token}` } : {} })
  if (!response.ok) throw new Error('Seat availability is temporarily unavailable.')
  return response.json()
}

export async function lockShowSeats(showId, seatIds, token) {
  const response = await fetch(`${API_URL}/shows/${showId}/seats/lock`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ seatIds }),
  })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Those seats could not be held.')
  return result
}

export async function releaseShowSeats(showId, seatIds, token) {
  const response = await fetch(`${API_URL}/shows/${showId}/seats/lock`, {
    method: 'DELETE', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ seatIds }),
  })
  if (!response.ok) throw new Error('The seat hold could not be released.')
}

export async function createBooking(showId, seatIds, token, idempotencyKey) {
  const response = await fetch(`${API_URL}/bookings`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}`, 'Idempotency-Key': idempotencyKey },
    body: JSON.stringify({ showId, seatIds }),
  })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Your booking could not be started.')
  return result
}

export async function checkoutBooking(reference, token, scenario) {
  const response = await fetch(`${API_URL}/checkout/bookings/${encodeURIComponent(reference)}`, {
    method: 'POST', headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` },
    body: JSON.stringify({ scenario }),
  })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Checkout could not be completed.')
  return result
}

export async function cancelBooking(reference, token) {
  const response = await fetch(`${API_URL}/checkout/bookings/${encodeURIComponent(reference)}/cancel`, { method: 'POST', headers: { Authorization: `Bearer ${token}` } })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Booking could not be cancelled.')
  return result
}

export async function getMyBookings(token) {
  const response = await fetch(`${API_URL}/bookings`, { headers: { Authorization: `Bearer ${token}` } })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Your bookings are temporarily unavailable.')
  return result
}

export async function getTickets(reference, token) {
  const response = await fetch(`${API_URL}/tickets/bookings/${encodeURIComponent(reference)}`, { headers: { Authorization: `Bearer ${token}` } })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Tickets are not ready yet.')
  return result
}

export async function getNotifications(token) {
  const response = await fetch(`${API_URL}/notifications`, { headers: { Authorization: `Bearer ${token}` } })
  if (!response.ok) throw new Error('Notifications are temporarily unavailable.')
  return response.json()
}

export async function markNotificationRead(id, token) {
  const response = await fetch(`${API_URL}/notifications/${id}/read`, { method: 'PATCH', headers: { Authorization: `Bearer ${token}` } })
  if (!response.ok) throw new Error('The notification could not be updated.')
}

async function adminRequest(path, token, method = 'GET', body) {
  const response = await fetch(`${API_URL}${path}`, { method, headers: { Authorization: `Bearer ${token}`, ...(body ? { 'Content-Type': 'application/json' } : {}) }, ...(body ? { body: JSON.stringify(body) } : {}) })
  const result = await response.json().catch(() => ({}))
  if (!response.ok) throw new Error(result.message || 'Admin operation failed.')
  return result
}

export const getAdminDashboard = (token) => adminRequest('/admin/dashboard', token)
export const createAdminMovie = (token, body) => adminRequest('/movies', token, 'POST', body)
export const createAdminTheatre = (token, body) => adminRequest('/theatres', token, 'POST', body)
export const createAdminScreen = (token, theatreId, body) => adminRequest(`/theatres/${theatreId}/screens`, token, 'POST', body)
export const createAdminSeatLayout = (token, theatreId, screenId, body) => adminRequest(`/theatres/${theatreId}/screens/${screenId}/seats`, token, 'POST', body)
export const getTheatreScreens = (theatreId) => fetch(`${API_URL}/theatres/${theatreId}/screens`).then((response) => response.ok ? response.json() : Promise.reject(new Error('Could not load screens.')))
export const createAdminShow = (token, body) => adminRequest('/shows', token, 'POST', body)
export const getAdminShows = (token) => adminRequest('/shows/admin', token)
export const cancelAdminShow = (token, showId, body) => adminRequest(`/shows/${showId}/cancel`, token, 'POST', body)
export const validateAdminTicket = (token, verificationCode) => adminRequest('/tickets/validate', token, 'POST', { verificationCode })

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
