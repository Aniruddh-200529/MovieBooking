package com.cinereserve.modules.booking;

import com.cinereserve.modules.theatre.ScreenSeat;
import java.time.LocalDateTime;
import java.util.List;

public record BookingView(String reference,Long showId,BookingStatus status,long totalPaise,
        LocalDateTime createdAt,LocalDateTime expiresAt,LocalDateTime confirmedAt,List<SeatView> seats) {
    public record SeatView(String rowLabel,int seatNumber,ScreenSeat.Category category,long pricePaise) {}
}
