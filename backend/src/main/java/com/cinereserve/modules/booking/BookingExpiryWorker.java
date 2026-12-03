package com.cinereserve.modules.booking;

import java.time.LocalDateTime;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class BookingExpiryWorker {
    private final BookingRepository bookings;private final BookingService service;
    public BookingExpiryWorker(BookingRepository bookings,BookingService service){this.bookings=bookings;this.service=service;}
    @Scheduled(fixedDelayString="${app.bookings.expiry-scan-ms:30000}")
    public void expirePending(){bookings.findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAtAsc(BookingStatus.PENDING_PAYMENT,LocalDateTime.now()).forEach(booking->service.expire(booking.getReference()));}
}
