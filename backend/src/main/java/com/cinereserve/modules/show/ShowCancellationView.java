package com.cinereserve.modules.show;

public record ShowCancellationView(
        Long showId,
        ShowCancellationStatus status,
        String reason,
        int processedBookings,
        int pendingBookings,
        String message) {}
