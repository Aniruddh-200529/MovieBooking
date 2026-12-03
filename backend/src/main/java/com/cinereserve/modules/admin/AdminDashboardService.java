package com.cinereserve.modules.admin;

import com.cinereserve.modules.booking.BookingRepository;
import com.cinereserve.modules.booking.BookingStatus;
import com.cinereserve.modules.movie.MovieRepository;
import com.cinereserve.modules.payment.PaymentRepository;
import com.cinereserve.modules.payment.PaymentStatus;
import com.cinereserve.modules.payment.PaymentType;
import com.cinereserve.modules.show.ShowRepository;
import com.cinereserve.modules.theatre.TheatreRepository;
import com.cinereserve.modules.user.UserRepository;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminDashboardService {
    private final UserRepository users;private final MovieRepository movies;private final TheatreRepository theatres;private final ShowRepository shows;private final BookingRepository bookings;private final PaymentRepository payments;
    public AdminDashboardService(UserRepository users,MovieRepository movies,TheatreRepository theatres,ShowRepository shows,BookingRepository bookings,PaymentRepository payments){this.users=users;this.movies=movies;this.theatres=theatres;this.shows=shows;this.bookings=bookings;this.payments=payments;}
    @Transactional(readOnly=true)
    public AdminDashboardView dashboard(){var recent=bookings.findAllByOrderByCreatedAtDesc(PageRequest.of(0,10)).stream().map(booking->new AdminDashboardView.RecentBooking(booking.getReference(),booking.getUserEmail(),booking.getShowId(),booking.getTotalPaise(),booking.getStatus(),booking.getCreatedAt())).toList();return new AdminDashboardView(users.countByRole(com.cinereserve.modules.user.UserRole.CUSTOMER),movies.countByActiveTrue(),theatres.countByActiveTrue(),shows.countByActiveTrueAndStartsAtAfter(LocalDateTime.now()),bookings.count(),bookings.countByStatus(BookingStatus.CONFIRMED),bookings.countByStatus(BookingStatus.PENDING_PAYMENT),payments.countByStatus(PaymentStatus.FAILED),payments.totalAmountPaise(PaymentType.CHARGE,PaymentStatus.SUCCEEDED),recent);}
}
