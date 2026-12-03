package com.cinereserve.modules.movie;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record MovieRequest(
        @NotBlank @Size(max = 160) String title,
        @NotBlank @Size(max = 80) String genre,
        @NotBlank @Size(max = 80) String language,
        @NotBlank @Size(max = 500) String synopsis,
        @Size(max = 500) String posterUrl,
        @Positive int durationMinutes,
        LocalDate releaseDate,
        @Size(max = 20) String certificate,
        boolean active) {}
