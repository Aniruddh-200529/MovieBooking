package com.cinereserve.modules.booking;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record BookingRequest(@NotNull Long showId,@NotEmpty @Size(max=8) List<Long> seatIds) {}
