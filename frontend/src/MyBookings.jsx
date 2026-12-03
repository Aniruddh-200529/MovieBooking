import { useEffect, useState } from 'react'
import { CalendarDays, Printer, Ticket, XCircle } from 'lucide-react'
import { QRCodeSVG } from 'qrcode.react'
import { cancelBooking, getMyBookings, getTickets } from './api.js'

export default function MyBookings({ token }) {
  const [bookings, setBookings] = useState([])
  const [tickets, setTickets] = useState({})
  const [notice, setNotice] = useState('')
  const [busy, setBusy] = useState('')

  async function refresh() {
    const items = await getMyBookings(token)
    setBookings(items)
    const issued = await Promise.all(items.filter((booking) => booking.status === 'CONFIRMED').map(async (booking) => [booking.reference, await getTickets(booking.reference, token).catch(() => [])]))
    setTickets(Object.fromEntries(issued))
  }
  useEffect(() => { refresh().catch((error) => setNotice(error.message)) }, [])

  async function cancel(reference) {
    if (!window.confirm('Cancel this booking and request its refund? The show must be at least four hours away.')) return
    setBusy(reference); setNotice('')
    try { const result = await cancelBooking(reference, token); setNotice(result.message); await refresh() }
    catch (error) { setNotice(error.message) }
    finally { setBusy('') }
  }

  return <section className="my-bookings">
    <div className="admin-heading"><div><div className="section-tag"><span className="tag-spark">✳</span> YOUR CINERESERVE</div><h2>My bookings</h2><p>Bookings and digital tickets tied to your account.</p></div><Ticket size={23} color="#dfa36e" /></div>
    {notice && <div className="admin-notice" role="status">{notice}</div>}
    {bookings.length ? <div className="booking-list">{bookings.map((booking) => <article className="booking-card" key={booking.reference}><div className="booking-card-heading"><div><span className="card-kicker">BOOKING {booking.reference.slice(0,8).toUpperCase()}</span><h3>Show #{booking.showId}</h3></div><span className={`booking-state ${booking.status.toLowerCase()}`}>{booking.status.replaceAll('_',' ')}</span></div><div className="booking-card-info"><span><CalendarDays size={14} /> {new Date(booking.createdAt).toLocaleString()}</span><b>₹{(booking.totalPaise / 100).toFixed(2)}</b></div><p className="booking-seat-names">Seats: {booking.seats.map((seat) => `${seat.rowLabel}${seat.seatNumber}`).join(', ')}</p>{tickets[booking.reference]?.map((ticket) => <article className="digital-ticket" key={ticket.ticketReference}><div><QRCodeSVG value={ticket.verificationCode} size={88} level="M" /><span>{ticket.ticketReference.slice(0,8).toUpperCase()}</span></div><section><b>{ticket.movieTitle}</b><small>{new Date(ticket.startsAt).toLocaleString()} · {ticket.theatreName}</small><strong>ROW {ticket.rowLabel} · SEAT {ticket.seatNumber}</strong><small>{ticket.theatreAddress}</small></section><span className="ticket-status">{ticket.status}</span></article>)}<div className="booking-card-actions">{booking.status === 'CONFIRMED' && <><button onClick={() => window.print()}><Printer size={13} /> Print tickets</button><button disabled={busy === booking.reference} onClick={() => cancel(booking.reference)}><XCircle size={13} /> {busy === booking.reference ? 'Cancelling…' : 'Cancel and refund'}</button></>}</div></article>)}</div> : <div className="empty-bookings"><Ticket size={25} /><h3>No bookings yet</h3><p>Pick a movie and book a seat to see your tickets here.</p></div>}
  </section>
}
