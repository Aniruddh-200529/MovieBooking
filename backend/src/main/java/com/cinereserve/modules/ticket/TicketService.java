package com.cinereserve.modules.ticket;

import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.booking.BookingSeat;
import com.cinereserve.modules.booking.BookingSeatRepository;
import com.cinereserve.modules.booking.BookingService;
import com.cinereserve.modules.booking.BookingStatus;
import com.cinereserve.modules.movie.MovieRepository;
import com.cinereserve.modules.show.ShowRepository;
import com.cinereserve.modules.theatre.TheatreRepository;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {
    private final TicketRepository tickets;private final BookingService bookings;private final BookingSeatRepository bookingSeats;private final ShowRepository shows;private final MovieRepository movies;private final TheatreRepository theatres;private final SecureRandom random=new SecureRandom();
    public TicketService(TicketRepository tickets,BookingService bookings,BookingSeatRepository bookingSeats,ShowRepository shows,MovieRepository movies,TheatreRepository theatres){this.tickets=tickets;this.bookings=bookings;this.bookingSeats=bookingSeats;this.shows=shows;this.movies=movies;this.theatres=theatres;}

    @Transactional
    public List<TicketView> issue(String bookingReference,String email){var booking=bookings.lockForPayment(bookingReference,email);if(booking.status()!=BookingStatus.CONFIRMED)throw new ConflictException("Tickets are issued after payment and booking confirmation.");var show=shows.findById(booking.showId()).filter(com.cinereserve.modules.show.MovieShow::isActive).orElseThrow(()->new ConflictException("Tickets cannot be issued for a cancelled show."));if(!tickets.existsByBookingReference(bookingReference)){List<BookingSeat> seats=bookingSeats.findByBookingId(bookingReferenceId(bookingReference));for(var seat:seats){tickets.save(new MovieTicket(UUID.randomUUID().toString(),newCode(),bookingReference,email,show.getId(),seat.getShowSeatId(),seat.getRowLabel(),seat.getSeatNumber()));}}
        return views(tickets.findByBookingReferenceAndUserEmailOrderByRowLabelAscSeatNumberAsc(bookingReference,email));
    }

    @Transactional(readOnly=true)
    public List<TicketView> get(String bookingReference,String email){var booking=bookings.get(bookingReference,email);if(booking.status()!=BookingStatus.CONFIRMED)throw new ConflictException("No tickets are available for this booking yet.");return views(tickets.findByBookingReferenceAndUserEmailOrderByRowLabelAscSeatNumberAsc(bookingReference,email));}

    @Transactional
    public void voidTickets(String bookingReference,String email){tickets.findByBookingReferenceAndUserEmail(bookingReference,email).forEach(MovieTicket::voidTicket);}

    @Transactional
    public TicketValidationView validate(String code){MovieTicket ticket=tickets.findLockedByVerificationCode(code).orElseThrow(()->new IllegalArgumentException("Ticket code is not valid."));if(ticket.getStatus()!=TicketStatus.ACTIVE)throw new ConflictException("Ticket has already been used or voided.");var show=shows.findById(ticket.getShowId()).orElseThrow();if(!show.isActive())throw new ConflictException("This show was cancelled. The ticket is no longer valid.");ticket.markScanned();var movie=movies.findById(show.getMovieId()).orElseThrow();var theatre=theatres.findById(show.getTheatreId()).orElseThrow();return new TicketValidationView(true,ticket.getTicketReference(),movie.getTitle(),theatre.getName(),ticket.getRowLabel(),ticket.getSeatNumber(),show.getStartsAt());}

    private List<TicketView> views(List<MovieTicket> records){return records.stream().map(ticket->{var show=shows.findById(ticket.getShowId()).orElseThrow();var movie=movies.findById(show.getMovieId()).orElseThrow();var theatre=theatres.findById(show.getTheatreId()).orElseThrow();return TicketView.from(ticket,movie.getTitle(),theatre.getName(),theatre.getAddress(),show.getStartsAt());}).toList();}
    private Long bookingReferenceId(String reference){return bookings.findInternalId(reference);}
    private String newCode(){byte[] bytes=new byte[32];random.nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
}
