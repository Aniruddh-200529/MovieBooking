import { beforeEach, describe, expect, it, vi } from 'vitest'
import { authenticate, getMovies, getShowSeats } from './api.js'

describe('CineReserve API client', () => {
  beforeEach(() => {
    vi.stubGlobal('fetch', vi.fn())
  })

  it('submits registration and returns the authenticated account', async () => {
    const result = { token: 'signed-token', user: { email: 'cine@example.com', role: 'CUSTOMER' } }
    fetch.mockResolvedValue({ ok: true, json: async () => result })

    await expect(authenticate('register', { fullName: 'Cine Fan', email: 'cine@example.com', password: 'password123' })).resolves.toEqual(result)
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/auth/register', expect.objectContaining({ method: 'POST' }))
  })

  it('shows the backend message when sign in is rejected', async () => {
    fetch.mockResolvedValue({ ok: false, json: async () => ({ message: 'Email or password is incorrect.' }) })

    await expect(authenticate('login', { email: 'cine@example.com', password: 'bad-pass' })).rejects.toThrow('Email or password is incorrect.')
  })

  it('encodes movie search filters and returns the catalogue', async () => {
    const films = [{ id: 4, title: 'Monsoon Letters' }]
    fetch.mockResolvedValue({ ok: true, json: async () => films })

    await expect(getMovies({ q: 'Monsoon Letters', genre: 'Romance' })).resolves.toEqual(films)
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/movies?q=Monsoon+Letters&genre=Romance')
  })

  it('sends the bearer token when loading per-show seat inventory', async () => {
    fetch.mockResolvedValue({ ok: true, json: async () => [{ id: 10, status: 'AVAILABLE' }] })

    await expect(getShowSeats(8, 'signed-token')).resolves.toEqual([{ id: 10, status: 'AVAILABLE' }])
    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/shows/8/seats', { headers: { Authorization: 'Bearer signed-token' } })
  })
})
