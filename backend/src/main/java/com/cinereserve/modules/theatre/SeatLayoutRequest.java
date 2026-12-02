package com.cinereserve.modules.theatre;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SeatLayoutRequest(@NotEmpty @Size(max=30) List<@Valid Row> rows) {
    public record Row(@NotBlank @Size(max=4) String label, @Min(1) @Max(40) int seats, ScreenSeat.Category category) {}
}
