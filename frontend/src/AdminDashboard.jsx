import { useEffect, useState } from 'react'
import { BadgeCheck, CalendarDays, Clapperboard, Film, MapPin, Plus, ScanLine, Ticket, Users } from 'lucide-react'
import { cancelAdminShow, createAdminMovie, createAdminSeatLayout, createAdminScreen, createAdminShow, createAdminTheatre, getAdminDashboard, getAdminShows, getMovies, getTheatreScreens, getTheatres, validateAdminTicket } from './api.js'

const emptyMovie = { title: '', genre: '', language: 'English', synopsis: '', durationMinutes: 120, releaseDate: '', certificate: 'U', posterUrl: '' }

export default function AdminDashboard({ token }) {
  const [stats, setStats] = useState(null)
  const [scheduledShows, setScheduledShows] = useState([])
  const [movies, setMovies] = useState([])
  const [theatres, setTheatres] = useState([])
  const [screens, setScreens] = useState([])
  const [movie, setMovie] = useState(emptyMovie)
  const [theatre, setTheatre] = useState({ name: '', city: 'Bengaluru', address: '' })
  const [show, setShow] = useState({ movieId: '', theatreId: '', screenId: '', startsAt: '', standard: '250', premium: '350', recliner: '500' })
  const [ticketCode, setTicketCode] = useState('')
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState(false)

  async function refresh() {
    const [dashboard, catalog, locations, showList] = await Promise.all([getAdminDashboard(token), getMovies(), getTheatres(), getAdminShows(token)])
    setStats(dashboard); setMovies(catalog); setTheatres(locations); setScheduledShows(showList)
  }
  useEffect(() => { refresh().catch((error) => setNotice(error.message)) }, [])
  useEffect(() => { if (show.theatreId) getTheatreScreens(show.theatreId).then(setScreens).catch(() => setScreens([])); else setScreens([]) }, [show.theatreId])

  async function submit(action) {
    setBusy(true); setNotice('')
    try { await action(); await refresh(); setNotice('Saved successfully.') }
    catch (error) { setNotice(error.message) }
    finally { setBusy(false) }
  }

  async function addTheatre(event) {
    event.preventDefault()
    await submit(async () => {
      const created = await createAdminTheatre(token, { ...theatre, active: true })
      const screen = await createAdminScreen(token, created.id, { name: 'Screen 1' })
      await createAdminSeatLayout(token, created.id, screen.id, { rows: [
        { label: 'A', seats: 8, category: 'PREMIUM' }, { label: 'B', seats: 8, category: 'STANDARD' },
        { label: 'C', seats: 8, category: 'STANDARD' }, { label: 'D', seats: 8, category: 'STANDARD' },
        { label: 'E', seats: 8, category: 'STANDARD' },
      ] })
      setTheatre({ name: '', city: theatre.city, address: '' })
    })
  }

  async function addShow(event) {
    event.preventDefault()
    await submit(async () => {
      await createAdminShow(token, { movieId: Number(show.movieId), theatreId: Number(show.theatreId), screenId: Number(show.screenId), startsAt: show.startsAt, standardPricePaise: Math.round(Number(show.standard) * 100), premiumPricePaise: Math.round(Number(show.premium) * 100), reclinerPricePaise: Math.round(Number(show.recliner) * 100), active: true })
    })
  }

  async function scan(event) {
    event.preventDefault(); setNotice('')
    try { const result = await validateAdminTicket(token, ticketCode.trim()); setNotice(`Valid ticket · ${result.movieTitle} · ${result.theatreName} · ${result.rowLabel}${result.seatNumber}`); setTicketCode('') }
    catch (error) { setNotice(error.message) }
  }

  async function cancelShow(item) {
    const reason = window.prompt(`Reason for cancelling show #${item.id}`, 'Cinema operations')
    if (reason === null) return
    setBusy(true); setNotice('')
    try {
      const result = await cancelAdminShow(token, item.id, { reason })
      await refresh()
      setNotice(result.message)
    } catch (error) { setNotice(error.message) }
    finally { setBusy(false) }
  }

  const cards = stats ? [
    ['Customers', stats.customers, <Users size={16} />], ['Active films', stats.activeMovies, <Film size={16} />],
    ['Theatres', stats.activeTheatres, <MapPin size={16} />], ['Upcoming shows', stats.upcomingShows, <CalendarDays size={16} />],
    ['Confirmed bookings', stats.confirmedBookings, <Ticket size={16} />], ['Successful revenue', `₹${(stats.successfulRevenuePaise / 100).toLocaleString('en-IN')}`, <BadgeCheck size={16} />],
  ] : []

  return <section className="admin-dashboard">
    <div className="admin-heading"><div><div className="section-tag"><span className="tag-spark">✳</span> OPERATIONS</div><h2>Admin dashboard</h2><p>Manage the cinema catalogue and monitor booking activity.</p></div><button className="refresh-admin" onClick={() => refresh().catch((error) => setNotice(error.message))}>Refresh</button></div>
    {notice && <div className="admin-notice" role="status">{notice}</div>}
    <div className="admin-stats">{cards.map(([label, value, icon]) => <article className="admin-stat" key={label}><span>{icon}</span><small>{label}</small><b>{value}</b></article>)}</div>
    <div className="admin-columns">
      <form className="admin-form" onSubmit={(event) => { event.preventDefault(); submit(async () => { await createAdminMovie(token, { ...movie, durationMinutes: Number(movie.durationMinutes), active: true, posterUrl: movie.posterUrl || null }); setMovie(emptyMovie) }) }}><div className="admin-form-title"><Film size={16} /><h3>Add a movie</h3></div><label>Title<input required maxLength="160" value={movie.title} onChange={(e) => setMovie({ ...movie, title: e.target.value })} /></label><div className="admin-field-row"><label>Genre<input required value={movie.genre} onChange={(e) => setMovie({ ...movie, genre: e.target.value })} /></label><label>Language<input required value={movie.language} onChange={(e) => setMovie({ ...movie, language: e.target.value })} /></label></div><label>Synopsis<textarea required maxLength="500" rows="3" value={movie.synopsis} onChange={(e) => setMovie({ ...movie, synopsis: e.target.value })} /></label><div className="admin-field-row"><label>Duration (min)<input type="number" min="1" required value={movie.durationMinutes} onChange={(e) => setMovie({ ...movie, durationMinutes: e.target.value })} /></label><label>Release date<input type="date" required value={movie.releaseDate} onChange={(e) => setMovie({ ...movie, releaseDate: e.target.value })} /></label></div><button disabled={busy} className="admin-submit"><Plus size={14} /> Add movie</button></form>
      <form className="admin-form" onSubmit={addTheatre}><div className="admin-form-title"><MapPin size={16} /><h3>Add a cinema</h3></div><p className="admin-help">Creates a first screen with a 40-seat starter layout.</p><label>Cinema name<input required maxLength="140" value={theatre.name} onChange={(e) => setTheatre({ ...theatre, name: e.target.value })} /></label><label>City<input required maxLength="100" value={theatre.city} onChange={(e) => setTheatre({ ...theatre, city: e.target.value })} /></label><label>Address<input required maxLength="240" value={theatre.address} onChange={(e) => setTheatre({ ...theatre, address: e.target.value })} /></label><button disabled={busy} className="admin-submit"><Plus size={14} /> Add cinema</button></form>
      <form className="admin-form" onSubmit={addShow}><div className="admin-form-title"><CalendarDays size={16} /><h3>Schedule a show</h3></div><label>Movie<select required value={show.movieId} onChange={(e) => setShow({ ...show, movieId: e.target.value })}><option value="">Choose a movie</option>{movies.map((item) => <option key={item.id} value={item.id}>{item.title}</option>)}</select></label><label>Cinema<select required value={show.theatreId} onChange={(e) => setShow({ ...show, theatreId: e.target.value, screenId: '' })}><option value="">Choose a cinema</option>{theatres.map((item) => <option key={item.id} value={item.id}>{item.name} · {item.city}</option>)}</select></label><label>Screen<select required value={show.screenId} onChange={(e) => setShow({ ...show, screenId: e.target.value })}><option value="">Choose a screen</option>{screens.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}</select></label><label>Start time<input required type="datetime-local" value={show.startsAt} onChange={(e) => setShow({ ...show, startsAt: e.target.value })} /></label><div className="admin-field-row"><label>Standard ₹<input type="number" min="1" value={show.standard} onChange={(e) => setShow({ ...show, standard: e.target.value })} /></label><label>Premium ₹<input type="number" min="1" value={show.premium} onChange={(e) => setShow({ ...show, premium: e.target.value })} /></label></div><label>Recliner ₹<input type="number" min="1" value={show.recliner} onChange={(e) => setShow({ ...show, recliner: e.target.value })} /></label><button disabled={busy} className="admin-submit"><Plus size={14} /> Schedule show</button></form>
      <form className="admin-form scan-form" onSubmit={scan}><div className="admin-form-title"><ScanLine size={16} /><h3>Validate a ticket</h3></div><p className="admin-help">Enter the QR verification code. Each ticket can be accepted once.</p><label>Verification code<input required value={ticketCode} onChange={(e) => setTicketCode(e.target.value)} /></label><button className="admin-submit"><ScanLine size={14} /> Scan ticket</button></form>
    </div>
    <section className="recent-bookings"><h3>Recent bookings</h3>{stats?.recentBookings?.length ? <div className="admin-table-wrap"><table><thead><tr><th>Reference</th><th>Customer</th><th>Show</th><th>Total</th><th>Status</th></tr></thead><tbody>{stats.recentBookings.map((item) => <tr key={item.reference}><td>{item.reference.slice(0,8).toUpperCase()}</td><td>{item.customerEmail}</td><td>#{item.showId}</td><td>₹{(item.amountPaise / 100).toFixed(2)}</td><td>{item.status.replace('_', ' ')}</td></tr>)}</tbody></table></div> : <p>No bookings yet.</p>}</section>
    <section className="recent-bookings"><h3>Show schedule</h3>{scheduledShows.length ? <div className="admin-table-wrap"><table><thead><tr><th>Show</th><th>Movie</th><th>Cinema</th><th>Start time</th><th>Status</th><th>Action</th></tr></thead><tbody>{scheduledShows.map((item) => <tr key={item.id}><td>#{item.id}</td><td>{movies.find((movieItem) => movieItem.id === item.movieId)?.title || `Movie #${item.movieId}`}</td><td>{theatres.find((theatreItem) => theatreItem.id === item.theatreId)?.name || `Cinema #${item.theatreId}`}</td><td>{new Date(item.startsAt).toLocaleString()}</td><td>{item.cancellationStatus === 'IN_PROGRESS' ? 'Cancellation in progress' : item.cancellationStatus === 'CANCELLED' ? 'Cancelled' : 'Scheduled'}</td><td>{item.cancellationStatus !== 'CANCELLED' && <button className="admin-submit" disabled={busy} onClick={() => cancelShow(item)}>{item.cancellationStatus === 'IN_PROGRESS' ? 'Retry cancellation' : 'Cancel show'}</button>}</td></tr>)}</tbody></table></div> : <p>No shows scheduled.</p>}</section>
  </section>
}
