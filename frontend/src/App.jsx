import { useEffect, useRef, useState } from 'react'
import { ArrowLeft, ArrowRight, Bell, Check, Clapperboard, Clock3, Eye, EyeOff, Film, LockKeyhole, Mail, MapPin, Popcorn, Search, Sparkles, Ticket, UserRound } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import AdminDashboard from './AdminDashboard.jsx'
import MyBookings from './MyBookings.jsx'
import { authenticate, getCurrentUser, getMovies, getShows, getTheatres, getShowSeats, lockShowSeats, releaseShowSeats, createBooking, checkoutBooking, getTickets, getNotifications, markNotificationRead } from './api.js'

const initialForm = { fullName: '', email: '', password: '' }

function App() {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState(initialForm)
  const [showPassword, setShowPassword] = useState(false)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [user, setUser] = useState(null)
  const [movies, setMovies] = useState([])
  const [movieQuery, setMovieQuery] = useState('')
  const [movieError, setMovieError] = useState('')
  const [theatres, setTheatres] = useState([])
  const [selectedMovie, setSelectedMovie] = useState(null)
  const [shows, setShows] = useState([])
  const [selectedShow, setSelectedShow] = useState(null)
  const [showSeats, setShowSeats] = useState([])
  const [selectedSeatIds, setSelectedSeatIds] = useState([])
  const [seatNotice, setSeatNotice] = useState('')
  const [seatBusy, setSeatBusy] = useState(false)
  const [pendingBooking, setPendingBooking] = useState(null)
  const [paymentStatus, setPaymentStatus] = useState('')
  const [tickets, setTickets] = useState([])
  const [notifications, setNotifications] = useState([])
  const [notificationOpen, setNotificationOpen] = useState(false)
  const [showAdmin, setShowAdmin] = useState(false)
  const [showBookings, setShowBookings] = useState(false)
  const bookingIdempotencyKey = useRef(null)

  useEffect(() => {
    const token = localStorage.getItem('cinereserve_token')
    if (token) getCurrentUser(token).then(setUser).catch(() => localStorage.removeItem('cinereserve_token'))
  }, [])

  useEffect(() => {
    getMovies(movieQuery ? { q: movieQuery } : {}).then(setMovies).catch((problem) => setMovieError(problem.message))
  }, [movieQuery])

  useEffect(() => { getTheatres().then(setTheatres).catch(() => setTheatres([])) }, [])
  useEffect(() => {
    if (user) getNotifications(localStorage.getItem('cinereserve_token')).then(setNotifications).catch(() => setNotifications([]))
    else setNotifications([])
  }, [user])
  useEffect(() => {
    if (!selectedMovie) { setShows([]); setSelectedShow(null); return }
    setSelectedShow(null)
    getShows(selectedMovie.id).then(setShows).catch(() => setShows([]))
  }, [selectedMovie])

  useEffect(() => {
    if (!selectedShow) return setShowSeats([])
    setSelectedSeatIds([])
    setPendingBooking(null)
    setPaymentStatus('')
    setTickets([])
    setSeatNotice('')
    getShowSeats(selectedShow.id, localStorage.getItem('cinereserve_token')).then((seats) => { setShowSeats(seats); setSelectedSeatIds(seats.filter((seat) => seat.heldByCurrentUser).map((seat) => seat.id)) }).catch((problem) => setSeatNotice(problem.message))
  }, [selectedShow, user])

  const update = (event) => setForm({ ...form, [event.target.name]: event.target.value })
  const switchMode = (next) => { setMode(next); setError('') }

  async function submit(event) {
    event.preventDefault()
    setError('')
    setBusy(true)
    try {
      const result = await authenticate(mode === 'register' ? 'register' : 'login', form)
      localStorage.setItem('cinereserve_token', result.token)
      setUser(result.user)
    } catch (problem) {
      setError(problem.message)
    } finally {
      setBusy(false)
    }
  }

  function signOut() {
    localStorage.removeItem('cinereserve_token')
    setUser(null)
    setForm(initialForm)
    setPendingBooking(null); setTickets([]); setSelectedSeatIds([]); setShowAdmin(false); setShowBookings(false)
    bookingIdempotencyKey.current = null
    if (selectedShow) getShowSeats(selectedShow.id).then(setShowSeats).catch(() => setShowSeats([]))
  }

  async function toggleSeat(seat) {
    if (pendingBooking) return
    if (seat.heldByCurrentUser) {
      try {
        await releaseShowSeats(selectedShow.id, [seat.id], localStorage.getItem('cinereserve_token'))
        setShowSeats((current) => current.map((item) => item.id === seat.id ? { ...item, status: 'AVAILABLE', heldByCurrentUser: false, lockedUntil: null } : item))
        setSelectedSeatIds((current) => current.filter((id) => id !== seat.id))
        bookingIdempotencyKey.current = null
      } catch (problem) { setSeatNotice(problem.message) }
      return
    }
    if (seat.status !== 'AVAILABLE') return
    bookingIdempotencyKey.current = null
    setSelectedSeatIds((current) => current.includes(seat.id) ? current.filter((id) => id !== seat.id) : current.length < 8 ? [...current, seat.id] : current)
  }

  async function holdSeats() {
    const token = localStorage.getItem('cinereserve_token')
    if (!token) { setSeatNotice('Sign in or create an account to hold seats.'); setMode('login'); return }
    setSeatBusy(true)
    setSeatNotice('')
    try {
      const held = await lockShowSeats(selectedShow.id, selectedSeatIds, token)
      setShowSeats((current) => current.map((seat) => held.find((item) => item.id === seat.id) || seat))
      bookingIdempotencyKey.current ||= crypto.randomUUID()
      const booking = await createBooking(selectedShow.id, selectedSeatIds, token, bookingIdempotencyKey.current)
      setPendingBooking(booking)
      setSeatNotice(`Booking ${booking.reference} is ready for payment. Your seats are held until ${new Date(booking.expiresAt).toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })}.`)
    } catch (problem) {
      setSeatNotice(problem.message)
      getShowSeats(selectedShow.id).then(setShowSeats).catch(() => {})
    } finally { setSeatBusy(false) }
  }

  async function payDemo(scenario) {
    setSeatBusy(true)
    setSeatNotice('')
    try {
      const result = await checkoutBooking(pendingBooking.reference, localStorage.getItem('cinereserve_token'), scenario)
      setPaymentStatus(result.payment?.status || '')
      setPendingBooking(result.booking)
      setSeatNotice(result.message)
      if (result.booking?.status === 'CONFIRMED') { setTickets(result.tickets || []); setSelectedSeatIds([]); getShowSeats(selectedShow.id, localStorage.getItem('cinereserve_token')).then(setShowSeats).catch(() => {}) }
      else if (result.booking?.status === 'PAYMENT_FAILED') { setPendingBooking(null); setSelectedSeatIds([]); getShowSeats(selectedShow.id, localStorage.getItem('cinereserve_token')).then(setShowSeats).catch(() => {}) }
    } catch (problem) { setSeatNotice(problem.message) } finally { setSeatBusy(false) }
  }

  async function readNotification(notification) {
    if (!notification.unread) return
    try {
      await markNotificationRead(notification.id, localStorage.getItem('cinereserve_token'))
      setNotifications((current) => current.map((item) => item.id === notification.id ? { ...item, unread: false } : item))
    } catch {}
  }

  return (
    <main className="page-shell">
      <header className="topbar">
        <a className="brand" href="#home" aria-label="CineReserve home"><span className="brand-mark"><Clapperboard size={19} strokeWidth={2.3} /></span><span>cine<span className="brand-light">reserve</span></span></a>
        <div className="location-pill"><MapPin size={14} /><span>Choose your city</span><span className="location-dot" /></div>
        <nav className="top-links"><a href="#movies">Movies</a><a href="#experience">Experience</a>{user ? <><button className="admin-nav" onClick={() => { setShowBookings(!showBookings); setShowAdmin(false) }}>{showBookings ? 'Browse movies' : 'My bookings'}</button>{user.role === 'ADMIN' && <button className="admin-nav" onClick={() => { setShowAdmin(!showAdmin); setShowBookings(false) }}>{showAdmin ? 'Customer view' : 'Admin'}</button>}<div className="notification-wrap"><button className="notification-button" aria-label="Notifications" onClick={() => setNotificationOpen(!notificationOpen)}><Bell size={16} />{notifications.some((item) => item.unread) && <i />}</button>{notificationOpen && <div className="notification-popover"><b>Your updates</b>{notifications.length ? notifications.slice(0,5).map((item) => <button key={item.id} className={`notification-item ${item.unread ? 'unread' : ''}`} onClick={() => readNotification(item)}><strong>{item.title}</strong><span>{item.message}</span><small>{new Date(item.createdAt).toLocaleString()}</small></button>) : <p>You’re all caught up.</p>}</div>}</div><button className="profile-chip" onClick={signOut}><span className="avatar">{user.fullName?.[0]}</span><span>{user.fullName?.split(' ')[0]}</span><span className="signout">Sign out</span></button></> : <button className="nav-signin" onClick={() => switchMode('login')}>Sign in <ArrowRight size={14} /></button>}</nav>
      </header>

      <section className="hero" id="home">
        <div className="hero-backdrop" />
        <div className="hero-grain" />
        <div className="hero-copy"><div className="eyebrow"><span className="eyebrow-line" /> THE NIGHT IS YOURS <Sparkles size={13} /></div><h1>Make tonight<br />a <em>movie night.</em></h1><p>Big stories. Better seats. Your kind of cinema.</p><div className="hero-meta"><span><Film size={14} /> The latest releases</span><i /><span><Ticket size={14} /> Book in a few taps</span></div></div>
        <div className="poster-stack" aria-hidden="true"><div className="poster poster-back"><span>THE</span><strong>LAST<br />LIGHT</strong><small>AN ORIGINAL STORY</small></div><div className="poster poster-front"><div className="poster-orbit" /><span>ONE NIGHT</span><strong>INTO<br />THE BLUE</strong><small>ONLY IN CINEMAS</small></div><div className="poster-caption"><span className="caption-star">✦</span><span>CURATED FOR<br /><b>THE BIG SCREEN</b></span></div></div>
        <div className="hero-index"><span>01</span><i /><span>03</span></div>
      </section>

      {user?.role === 'ADMIN' && showAdmin ? <AdminDashboard token={localStorage.getItem('cinereserve_token')} /> : showBookings && user ? <MyBookings token={localStorage.getItem('cinereserve_token')} /> : <>
      <section className="movie-section" id="movies">
        <div className="movie-heading"><div><div className="section-tag"><span className="tag-spark">✳</span> NOW SHOWING</div><h2>Find your <em>next favourite.</em></h2></div><label className="search-box"><Search size={15} /><input value={movieQuery} onChange={(event) => setMovieQuery(event.target.value)} placeholder="Search films" aria-label="Search films" /></label></div>
        {movieError ? <p className="catalog-message">{movieError}</p> : movies.length ? <div className="movie-grid">{movies.map((movie, index) => <article className={`movie-card tone-${index % 4}`} key={movie.id}><div className="movie-art"><span className="movie-cert">{movie.certificate || 'NOW SHOWING'}</span><span className="movie-number">0{index + 1}</span><strong>{movie.title}</strong><small>{movie.genre.toUpperCase()} · {movie.language.toUpperCase()}</small></div><div className="movie-details"><span><Clock3 size={13} /> {Math.floor(movie.durationMinutes / 60)}h {movie.durationMinutes % 60}m</span><span>{movie.releaseDate}</span></div><p>{movie.synopsis}</p><button className="showtimes-button" onClick={() => setSelectedMovie(movie)}>{selectedMovie?.id === movie.id ? 'Showtimes selected' : 'View showtimes'} <ArrowRight size={13} /></button></article>)}</div> : <p className="catalog-message">No films match that search yet.</p>}
        {selectedMovie && <div className="showtime-panel"><div><span className="card-kicker">PICK A SHOW</span><h3>{selectedMovie.title}</h3></div>{shows.length ? <div className="showtime-list">{shows.map((show) => { const theatre = theatres.find((item) => item.id === show.theatreId); return <button key={show.id} onClick={() => setSelectedShow(show)} className={`showtime-option ${selectedShow?.id === show.id ? 'selected' : ''}`}><b>{new Date(show.startsAt).toLocaleDateString(undefined, { weekday: 'short', month: 'short', day: 'numeric' })}</b><span>{new Date(show.startsAt).toLocaleTimeString(undefined, { hour: 'numeric', minute: '2-digit' })}</span><small>{theatre?.name || 'Cinema'} · {theatre?.city || ''}</small></button> })}</div> : <p className="catalog-message">No upcoming showtimes yet. Please check back soon.</p>}
          {selectedShow && <div className="seat-picker"><div className="seat-picker-heading"><div><span className="card-kicker">SELECT YOUR SEATS</span><p>Up to 8 seats · holds expire after 5 minutes</p></div><div className="seat-legend"><span><i className="available" /> Available</span><span><i className="chosen" /> Selected</span><span><i className="unavailable" /> Taken</span></div></div><div className="screen-curve"><span>SCREEN</span></div>{seatNotice && <p className="seat-notice" role="status">{seatNotice}</p>}{showSeats.length ? <div className="seat-rows">{[...new Set(showSeats.map((seat) => seat.rowLabel))].map((row) => <div className="seat-row" key={row}><span className="row-label">{row}</span>{showSeats.filter((seat) => seat.rowLabel === row).map((seat) => <button key={seat.id} title={`${seat.rowLabel}${seat.seatNumber} · ₹${(seat.pricePaise / 100).toFixed(0)} · ${seat.status.toLowerCase()}`} disabled={seat.status !== 'AVAILABLE' && !seat.heldByCurrentUser} className={`seat ${selectedSeatIds.includes(seat.id) ? 'chosen' : seat.status !== 'AVAILABLE' ? 'unavailable' : seat.category.toLowerCase()}`} onClick={() => toggleSeat(seat)}>{seat.seatNumber}</button>)}</div>)}</div> : !seatNotice && <p className="catalog-message">Loading seats…</p>}{pendingBooking && <div className="booking-summary"><span>Booking reference <b>{pendingBooking.reference}</b></span><span>Payment due <b>₹{(pendingBooking.totalPaise / 100).toFixed(2)}</b></span></div>}<div className="seat-total"><span>{selectedSeatIds.length ? `${selectedSeatIds.length} seat${selectedSeatIds.length > 1 ? 's' : ''} selected` : 'Choose your seats'}</span><b>₹{(showSeats.filter((seat) => selectedSeatIds.includes(seat.id)).reduce((total, seat) => total + seat.pricePaise, 0) / 100).toFixed(2)}</b></div>{pendingBooking ? <div className="payment-actions"><p>Demo checkout · no real money is charged</p><button className="primary-button hold-button" disabled={seatBusy || paymentStatus === 'SUCCEEDED'} onClick={() => payDemo('SUCCESS')}>{seatBusy ? 'Processing…' : paymentStatus === 'SUCCEEDED' ? 'Payment succeeded' : 'Pay securely'} <ArrowRight size={15} /></button><button className="demo-fail" disabled={seatBusy} onClick={() => payDemo('FAIL')}>Simulate a declined payment</button></div> : <button className="primary-button hold-button" disabled={seatBusy || selectedSeatIds.length === 0} onClick={holdSeats}>{seatBusy ? 'Creating booking…' : 'Hold seats & continue'} <ArrowRight size={15} /></button>}{tickets.length>0 && <section className="ticket-list"><div className="card-kicker">YOUR DIGITAL TICKETS</div>{tickets.map((ticket) => <article className="digital-ticket print-ticket" key={ticket.ticketReference}><div><QRCodeSVG value={ticket.verificationCode} size={104} level="M" /><span>{ticket.ticketReference.slice(0,8).toUpperCase()}</span></div><section><b>{ticket.movieTitle}</b><small>{new Date(ticket.startsAt).toLocaleString()} · {ticket.theatreName}</small><strong>ROW {ticket.rowLabel} · SEAT {ticket.seatNumber}</strong><small>{ticket.theatreAddress}</small></section><span className="ticket-status">{ticket.status}</span></article>)}<button className="showtimes-button" onClick={() => window.print()}>Print / save tickets</button></section>}</div>}
        </div>}
      </section>

      <section className="content-grid">
        <div className="welcome-panel"><div className="section-tag"><span className="tag-spark">✳</span> A LITTLE SOMETHING FOR EVERY MOOD</div><h2>Stories worth<br />stepping out for.</h2><p className="welcome-description">Find the film, pick your seats, and leave the rest to us. The opening credits are closer than you think.</p><div className="feature-list"><div><span className="feature-icon"><Ticket size={17} /></span><span><b>Your seat, your choice</b><small>Find the perfect spot in the house.</small></span></div><div><span className="feature-icon"><Popcorn size={17} /></span><span><b>A smoother kind of movie night</b><small>Your tickets, all in one place.</small></span></div></div><div className="quote-note"><span>“</span><p>Popcorn tastes better when<br />you book ahead.</p><i>— SOMEONE WISE</i></div></div>

          <section className="auth-card" aria-label={mode === 'login' ? 'Sign in' : 'Create account'}>
            {user ? <div className="signed-in"><div className="success-icon"><Check size={24} /></div><div className="card-kicker">YOU'RE ON THE LIST</div><h2>Welcome in,<br /><span>{user.fullName?.split(' ')[0]}.</span></h2><p>Your CineReserve account is ready. Browse showtimes, book seats, and find your tickets in one place.</p><div className="account-row"><span className="avatar large">{user.fullName?.[0]}</span><span><b>{user.fullName}</b><small>{user.email}</small></span><span className="role-pill">{user.role}</span></div><button className="primary-button" onClick={signOut}>Sign out <ArrowRight size={16} /></button></div> : <>
              <div className="card-topline"><span className="card-kicker">{mode === 'register' ? 'YOUR FRONT ROW STARTS HERE' : 'WELCOME BACK, CINEPHILE'}</span><span className="card-icon"><Clapperboard size={17} /></span></div>
              <h2>{mode === 'register' ? <>Create your<br /><span>movie account.</span></> : <>Your next story<br /><span>starts here.</span></>}</h2>
              <p className="card-intro">{mode === 'register' ? 'One account. All the films you love.' : 'Sign in to pick up where the previews left off.'}</p>
              <form onSubmit={submit}>
                {mode === 'register' && <label className="field"><span>Your name</span><span className="input-wrap"><UserRound size={16} /><input autoComplete="name" name="fullName" placeholder="Alex Morgan" value={form.fullName} onChange={update} minLength="2" maxLength="100" required /></span></label>}
                <label className="field"><span>Email address</span><span className="input-wrap"><Mail size={16} /><input type="email" autoComplete="email" name="email" placeholder="you@example.com" value={form.email} onChange={update} maxLength="190" required /></span></label>
                <label className="field"><span>Password</span><span className="input-wrap"><LockKeyhole size={16} /><input type={showPassword ? 'text' : 'password'} autoComplete={mode === 'register' ? 'new-password' : 'current-password'} name="password" placeholder={mode === 'register' ? 'At least 8 characters' : 'Enter your password'} value={form.password} onChange={update} minLength={mode === 'register' ? 8 : 1} maxLength="72" required /><button className="password-toggle" type="button" onClick={() => setShowPassword(!showPassword)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button></span></label>
                {error && <div className="error-message" role="alert">{error}</div>}
                <button className="primary-button" type="submit" disabled={busy}>{busy ? 'One moment…' : mode === 'register' ? 'Create my account' : 'Sign in to CineReserve'} <ArrowRight size={16} /></button>
              </form>
              <div className="switch-mode">{mode === 'register' ? 'Already have an account?' : 'New around here?'} <button onClick={() => switchMode(mode === 'register' ? 'login' : 'register')}>{mode === 'register' ? 'Sign in' : 'Create an account'}</button></div>
              <div className="secure-note"><LockKeyhole size={12} /> YOUR DETAILS ARE ENCRYPTED & SECURE</div>
            </>}
          </section>
      </section>

      </>}
      <footer className="footer" id="experience"><a className="brand footer-brand" href="#home"><span className="brand-mark"><Clapperboard size={17} /></span><span>cine<span className="brand-light">reserve</span></span></a><span>Good stories stay with you.</span><button onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}>BACK TO TOP <ArrowLeft size={13} /></button><span className="footer-copy">© 2026 CINERESERVE</span></footer>
    </main>
  )
}

export default App
