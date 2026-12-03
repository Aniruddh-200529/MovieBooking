package com.cinereserve.modules.show;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

public record ShowRequest(@NotNull Long movieId,@NotNull Long theatreId,@NotNull Long screenId,
        @NotNull @Future LocalDateTime startsAt,@Positive long standardPricePaise,
        @Positive long premiumPricePaise,@Positive long reclinerPricePaise,boolean active) {}
