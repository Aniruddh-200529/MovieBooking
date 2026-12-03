package com.cinereserve.modules.ticket;

import java.time.LocalDateTime;

public record TicketValidationView(boolean valid,String ticketReference,String movieTitle,String theatreName,
        String rowLabel,int seatNumber,LocalDateTime showStartsAt) {}
