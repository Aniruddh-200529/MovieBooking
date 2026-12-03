package com.cinereserve.modules.booking;

import java.util.List;
import java.time.LocalDateTime;
import java.util.Collection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingSeatRepository extends JpaRepository<BookingSeat,Long> {
    List<BookingSeat> findByBookingIdOrderByRowLabelAscSeatNumberAsc(Long bookingId);
    List<BookingSeat> findByBookingId(Long bookingId);
    @Query("select count(seat) from BookingSeat seat join Booking booking on booking.id=seat.bookingId where seat.showSeatId in :seatIds and booking.status=:status and booking.expiresAt>:now")
    long countActivePendingBookings(@Param("seatIds") Collection<Long> seatIds,@Param("status") BookingStatus status,@Param("now") LocalDateTime now);
}
