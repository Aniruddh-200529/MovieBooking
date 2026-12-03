package com.cinereserve.modules.ticket;

import java.time.LocalDateTime;

public record TicketView(String ticketReference,String verificationCode,String bookingReference,String movieTitle,
        String theatreName,String theatreAddress,LocalDateTime startsAt,String rowLabel,int seatNumber,
        TicketStatus status,LocalDateTime issuedAt,LocalDateTime scannedAt) {
    static TicketView from(MovieTicket ticket,String movie,String theatre,String address,LocalDateTime startsAt){return new TicketView(ticket.getTicketReference(),ticket.getVerificationCode(),ticket.getBookingReference(),movie,theatre,address,startsAt,ticket.getRowLabel(),ticket.getSeatNumber(),ticket.getStatus(),ticket.getIssuedAt(),ticket.getScannedAt());}
}
