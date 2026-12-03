package com.cinereserve.modules.admin;

import com.cinereserve.modules.booking.BookingStatus;
import java.time.LocalDateTime;
import java.util.List;

public record AdminDashboardView(long customers,long activeMovies,long activeTheatres,long upcomingShows,
        long bookings,long confirmedBookings,long pendingPayments,long failedPayments,long successfulRevenuePaise,
        List<RecentBooking> recentBookings) {
    public record RecentBooking(String reference,String customerEmail,long showId,long amountPaise,BookingStatus status,LocalDateTime createdAt) {}
}
