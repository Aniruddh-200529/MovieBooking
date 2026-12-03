package com.cinereserve.modules.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class BookingTest {
    @Test
    void confirmsBeforeTheSeatHoldExpires() {
        var booking = new Booking("ref-1", "cine@example.com", 3L, 50000, "request-1", "fingerprint", LocalDateTime.now().plusMinutes(5));

        booking.confirm();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(booking.getConfirmedAt()).isNotNull();
    }

    @Test
    void refusesConfirmationAfterTheSeatHoldExpires() {
        var booking = new Booking("ref-2", "cine@example.com", 3L, 50000, "request-2", "fingerprint", LocalDateTime.now().minusSeconds(1));

        assertThatThrownBy(booking::confirm).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("hold expired");
        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING_PAYMENT);
    }

    @Test
    void marksOnlyPendingBookingsAsPaymentFailed() {
        var booking = new Booking("ref-3", "cine@example.com", 3L, 50000, "request-3", "fingerprint", LocalDateTime.now().plusMinutes(5));

        booking.failPayment();

        assertThat(booking.getStatus()).isEqualTo(BookingStatus.PAYMENT_FAILED);
    }
}
