package com.cinereserve.modules.show;

import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.booking.BookingRepository;
import com.cinereserve.modules.booking.BookingStatus;
import com.cinereserve.modules.movie.MovieRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShowCancellationStateService {
    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
            BookingStatus.PENDING_PAYMENT, BookingStatus.CONFIRMED);

    private final ShowRepository shows;
    private final BookingRepository bookings;
    private final MovieRepository movies;

    public ShowCancellationStateService(ShowRepository shows, BookingRepository bookings, MovieRepository movies) {
        this.shows = shows;
        this.bookings = bookings;
        this.movies = movies;
    }

    @Transactional
    public CancellationContext begin(Long showId, String reason) {
        MovieShow show = shows.findLockedById(showId)
                .orElseThrow(() -> new IllegalArgumentException("Show not found."));
        if (show.getCancellationStatus() == ShowCancellationStatus.SCHEDULED && !show.isActive()) {
            throw new ConflictException("This show is inactive and cannot enter cancellation processing.");
        }
        show.beginCancellation(reason);
        String movieTitle = movies.findById(show.getMovieId())
                .map(movie -> movie.getTitle())
                .orElse("Movie");
        return new CancellationContext(show.getId(), movieTitle, show.getStartsAt(),
                show.getCancellationReason(), show.getCancellationStatus());
    }

    @Transactional(readOnly = true)
    public List<MovieShow> inProgress() {
        return shows.findByCancellationStatusOrderByCancellationStartedAtAsc(ShowCancellationStatus.IN_PROGRESS);
    }

    @Transactional
    public ShowCancellationView completeIfReady(Long showId, int processedBookings) {
        MovieShow show = shows.findLockedById(showId)
                .orElseThrow(() -> new IllegalArgumentException("Show not found."));
        long pending = bookings.countByShowIdAndStatusIn(showId, ACTIVE_BOOKING_STATUSES);
        if (pending == 0) show.completeCancellation();
        String message = pending == 0
                ? "The show was cancelled and all affected bookings were processed."
                : "The show is hidden from new bookings. Refund or booking processing will be retried automatically.";
        return new ShowCancellationView(showId, show.getCancellationStatus(), show.getCancellationReason(),
                processedBookings, Math.toIntExact(pending), message);
    }

    public record CancellationContext(Long showId, String movieTitle, LocalDateTime startsAt,
            String reason, ShowCancellationStatus status) {}
}
