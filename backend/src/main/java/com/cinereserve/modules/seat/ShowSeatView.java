package com.cinereserve.modules.seat;

import com.cinereserve.modules.theatre.ScreenSeat;
import java.time.LocalDateTime;

public record ShowSeatView(Long id,String rowLabel,int seatNumber,ScreenSeat.Category category,
        ShowSeat.Status status,long pricePaise,LocalDateTime lockedUntil,boolean heldByCurrentUser) {
    static ShowSeatView from(ShowSeat seat,boolean expireLock,boolean mine){return new ShowSeatView(seat.getId(),seat.getRowLabel(),seat.getSeatNumber(),seat.getCategory(),expireLock?ShowSeat.Status.AVAILABLE:seat.getStatus(),seat.getPricePaise(),expireLock?null:seat.getLockedUntil(),mine&&!expireLock);}
}
