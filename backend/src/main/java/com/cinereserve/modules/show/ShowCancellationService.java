package com.cinereserve.modules.show;

import com.cinereserve.modules.booking.BookingRepository;
import com.cinereserve.modules.booking.BookingStatus;
import com.cinereserve.modules.notification.NotificationService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class ShowCancellationService {
    private static final Logger log = LoggerFactory.getLogger(ShowCancellationService.class);
    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
            BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED);

    private final ShowCancellationStateService state;
    private final ShowCancellationProcessor processor;
    private final BookingRepository bookings;
    private final NotificationService notifications;

    public ShowCancellationService(ShowCancellationStateService state, ShowCancellationProcessor processor,
            BookingRepository bookings, NotificationService notifications) {
        this.state = state;
        this.processor = processor;
        this.bookings = bookings;
        this.notifications = notifications;
    }

    public ShowCancellationView cancel(Long showId, String requestedReason) {
        String reason = requestedReason == null || requestedReason.isBlank()
                ? "Cancelled by theatre administration"
                : requestedReason.trim();
        var context = state.begin(showId, reason);
        if (context.status() == ShowCancellationStatus.CANCELLED) {
            return state.completeIfReady(showId, 0);
        }

        int processed = 0;
        for (var booking : bookings.findByShowIdAndStatusInOrderByCreatedAtAsc(showId, ACTIVE_BOOKING_STATUSES)) {
            try {
                notifications.showCancellationStarted(booking.getUserEmail(), booking.getReference(),
                        context.movieTitle(), context.startsAt(), context.reason());
                var outcome = processor.cancelBooking(showId, booking.getReference(), booking.getUserEmail());
                if (outcome.cancelled()) processed++;
                if (outcome.refunded()) {
                    notifications.showCancellationRefunded(outcome.email(), outcome.bookingReference());
                }
            } catch (RuntimeException failure) {
                log.warn("Show cancellation for booking {} will be retried: {}", booking.getReference(), failure.getMessage());
            }
        }
        return state.completeIfReady(showId, processed);
    }

    @Scheduled(fixedDelayString = "${app.shows.cancellation-retry-ms:30000}")
    public void retryPendingCancellations() {
        for (MovieShow show : state.inProgress()) {
            try {
                cancel(show.getId(), show.getCancellationReason());
            } catch (RuntimeException failure) {
                log.warn("Show cancellation retry for show {} failed: {}", show.getId(), failure.getMessage());
            }
        }
    }
}
