package com.cinereserve.modules.booking;

import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.seat.SeatService;
import com.cinereserve.modules.seat.ShowSeat;
import com.cinereserve.modules.seat.ShowSeatRepository;
import com.cinereserve.modules.show.MovieShow;
import com.cinereserve.modules.show.ShowRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {
    private final BookingRepository bookings; private final BookingSeatRepository bookingSeats; private final ShowSeatRepository showSeats; private final ShowRepository shows; private final SeatService seatService;
    public BookingService(BookingRepository bookings,BookingSeatRepository bookingSeats,ShowSeatRepository showSeats,ShowRepository shows,SeatService seatService){this.bookings=bookings;this.bookingSeats=bookingSeats;this.showSeats=showSeats;this.shows=shows;this.seatService=seatService;}

    @Transactional
    public BookingView create(BookingRequest request,String email,String idempotencyKey){
        if(idempotencyKey==null||idempotencyKey.isBlank()||idempotencyKey.length()>100)throw new IllegalArgumentException("A valid Idempotency-Key header is required.");
        var seatIds=request.seatIds().stream().distinct().sorted().toList();if(seatIds.size()!=request.seatIds().size())throw new IllegalArgumentException("A seat was selected more than once.");
        String fingerprint=fingerprint(request.showId(),seatIds);
        var existing=bookings.findByUserEmailAndIdempotencyKey(email,idempotencyKey);
        if(existing.isPresent()){Booking prior=existing.get();if(!prior.getRequestFingerprint().equals(fingerprint))throw new ConflictException("This idempotency key was already used for a different booking request.");return view(prior);}
        MovieShow show=shows.findLockedById(request.showId()).filter(MovieShow::isActive).orElseThrow(()->new IllegalArgumentException("Show not found."));
        if(!show.getStartsAt().isAfter(LocalDateTime.now()))throw new IllegalArgumentException("This show has already started.");
        var locked=showSeats.lockSeats(show.getId(),seatIds);if(locked.size()!=seatIds.size())throw new IllegalArgumentException("One or more selected seats are not part of this show.");
        existing=bookings.findByUserEmailAndIdempotencyKey(email,idempotencyKey);
        if(existing.isPresent()){Booking prior=existing.get();if(!prior.getRequestFingerprint().equals(fingerprint))throw new ConflictException("This idempotency key was already used for a different booking request.");return view(prior);}
        LocalDateTime now=LocalDateTime.now();for(ShowSeat seat:locked){if(!seat.isHeldBy(email,now))throw new ConflictException("Hold all selected seats before creating a booking.");}
        if(bookingSeats.countActivePendingBookings(seatIds,BookingStatus.PENDING_PAYMENT,now)>0)throw new ConflictException("These seats already have a pending checkout. Finish it or wait for the hold to expire.");
        long total=locked.stream().mapToLong(ShowSeat::getPricePaise).sum();LocalDateTime expiry=locked.stream().map(ShowSeat::getLockedUntil).min(LocalDateTime::compareTo).orElseThrow();
        Booking booking=bookings.saveAndFlush(new Booking(UUID.randomUUID().toString(),email,show.getId(),total,idempotencyKey,fingerprint,expiry));
        bookingSeats.saveAll(locked.stream().map(seat->new BookingSeat(booking.getId(),seat.getId(),seat.getRowLabel(),seat.getSeatNumber(),seat.getCategory(),seat.getPricePaise())).toList());
        return view(booking);
    }

    @Transactional(readOnly=true)
    public List<BookingView> history(String email){return bookings.findByUserEmailOrderByCreatedAtDesc(email).stream().map(this::view).toList();}
    @Transactional(readOnly=true)
    public BookingView get(String reference,String email){return view(bookings.findByReferenceAndUserEmail(reference,email).orElseThrow(()->new IllegalArgumentException("Booking not found.")));}
    @Transactional(readOnly=true)
    public Long findInternalId(String reference){return bookings.findByReference(reference).map(Booking::getId).orElseThrow(()->new IllegalArgumentException("Booking not found."));}
    @Transactional public BookingView lockForShowCancellation(String reference,Long showId){Booking booking=bookings.findLockedByReference(reference).orElseThrow(()->new IllegalArgumentException("Booking not found."));if(!booking.getShowId().equals(showId))throw new IllegalArgumentException("Booking does not belong to this show.");return view(booking);}
    @Transactional
    public BookingView confirm(String reference){Booking booking=bookings.findLockedByReference(reference).orElseThrow(()->new IllegalArgumentException("Booking not found."));if(booking.getStatus()==BookingStatus.CONFIRMED)return view(booking);if(booking.getStatus()!=BookingStatus.PENDING_PAYMENT)throw new ConflictException("This booking is no longer waiting for confirmation.");var seats=bookingSeats.findByBookingIdOrderByRowLabelAscSeatNumberAsc(booking.getId());seatService.confirm(booking.getShowId(),seats.stream().map(BookingSeat::getShowSeatId).toList(),booking.getUserEmail(),booking.getId());booking.confirm();return view(booking);}
    @Transactional
    public BookingView lockForPayment(String reference,String email){Booking booking=bookings.findLockedByReferenceAndUserEmail(reference,email).orElseThrow(()->new IllegalArgumentException("Booking not found."));return view(booking);}
    @Transactional
    public BookingView failPayment(String reference){Booking booking=bookings.findByReference(reference).orElseThrow(()->new IllegalArgumentException("Booking not found."));if(booking.getStatus()==BookingStatus.PENDING_PAYMENT){booking.failPayment();var seats=bookingSeats.findByBookingIdOrderByRowLabelAscSeatNumberAsc(booking.getId());seatService.release(booking.getShowId(),seats.stream().map(BookingSeat::getShowSeatId).toList(),booking.getUserEmail());}return view(booking);}
    @Transactional
    public BookingView cancelConfirmed(String reference,String email){Booking booking=bookings.findLockedByReferenceAndUserEmail(reference,email).orElseThrow(()->new IllegalArgumentException("Booking not found."));if(booking.getStatus()==BookingStatus.CANCELLED)return view(booking);booking.cancelConfirmed();seatService.cancelBooking(booking.getShowId(),booking.getId());return view(booking);}
    @Transactional
    public BookingView cancelForShow(String reference,Long showId){Booking booking=bookings.findLockedByReference(reference).orElseThrow(()->new IllegalArgumentException("Booking not found."));if(!booking.getShowId().equals(showId))throw new IllegalArgumentException("Booking does not belong to this show.");if(booking.getStatus()==BookingStatus.CANCELLED)return view(booking);var seats=bookingSeats.findByBookingIdOrderByRowLabelAscSeatNumberAsc(booking.getId());var seatIds=seats.stream().map(BookingSeat::getShowSeatId).toList();if(booking.getStatus()==BookingStatus.PENDING_PAYMENT){booking.cancel();seatService.releasePendingHolds(booking.getShowId(),seatIds);}else if(booking.getStatus()==BookingStatus.CONFIRMED){booking.cancelConfirmed();seatService.cancelBooking(booking.getShowId(),booking.getId());}return view(booking);}
    @Transactional
    public BookingView expire(String reference){Booking booking=bookings.findLockedByReference(reference).orElseThrow(()->new IllegalArgumentException("Booking not found."));if(booking.getStatus()==BookingStatus.PENDING_PAYMENT&&!booking.getExpiresAt().isAfter(LocalDateTime.now())){booking.expire();var seats=bookingSeats.findByBookingIdOrderByRowLabelAscSeatNumberAsc(booking.getId());seatService.release(booking.getShowId(),seats.stream().map(BookingSeat::getShowSeatId).toList(),booking.getUserEmail());}return view(booking);}

    private BookingView view(Booking booking){var seats=bookingSeats.findByBookingIdOrderByRowLabelAscSeatNumberAsc(booking.getId()).stream().map(seat->new BookingView.SeatView(seat.getRowLabel(),seat.getSeatNumber(),seat.getCategory(),seat.getPricePaise())).toList();return new BookingView(booking.getReference(),booking.getShowId(),booking.getStatus(),booking.getTotalPaise(),booking.getCreatedAt(),booking.getExpiresAt(),booking.getConfirmedAt(),seats);}
    private String fingerprint(Long showId,List<Long> ids){try{var digest=MessageDigest.getInstance("SHA-256");return HexFormat.of().formatHex(digest.digest((showId+":"+ids).getBytes(StandardCharsets.UTF_8)));}catch(Exception impossible){throw new IllegalStateException(impossible);}}
}
