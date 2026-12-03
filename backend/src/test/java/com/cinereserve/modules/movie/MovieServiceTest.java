package com.cinereserve.modules.movie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MovieServiceTest {
    @Mock MovieRepository movies;
    @InjectMocks MovieService service;

    @Test
    void browseFiltersByTitleGenreAndLanguage() {
        var romance = new Movie("Monsoon Letters", "Romance", "Hindi", "Letters return.", null, 109, LocalDate.now(), "U", true);
        var adventure = new Movie("Into the Blue", "Adventure", "English", "A deep sea signal.", null, 126, LocalDate.now(), "UA 13+", true);
        when(movies.findByActiveTrueOrderByReleaseDateDesc()).thenReturn(List.of(romance, adventure));

        var result = service.browse("monsoon", "Romance", "Hindi");

        assertThat(result).containsExactly(romance);
    }

    @Test
    void browseReturnsAllActiveMoviesWhenFiltersAreBlank() {
        var film = new Movie("Orbit Nine", "Sci-Fi", "English", "A silent orbital station.", null, 134, LocalDate.now(), "UA 16+", true);
        when(movies.findByActiveTrueOrderByReleaseDateDesc()).thenReturn(List.of(film));

        assertThat(service.browse(" ", null, null)).containsExactly(film);
    }
}
