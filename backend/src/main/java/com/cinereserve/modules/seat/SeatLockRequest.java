package com.cinereserve.modules.seat;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SeatLockRequest(@NotEmpty @Size(max=8) List<Long> seatIds) {}
