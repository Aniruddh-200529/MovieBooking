package com.cinereserve.modules.movie;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovieService {
    private final MovieRepository movies;
    public MovieService(MovieRepository movies) { this.movies = movies; }

    @Transactional(readOnly = true)
    public List<Movie> browse(String query, String genre, String language) {
        return movies.findByActiveTrueOrderByReleaseDateDesc().stream()
                .filter(movie -> query == null || query.isBlank() || movie.getTitle().toLowerCase().contains(query.trim().toLowerCase()))
                .filter(movie -> genre == null || genre.isBlank() || movie.getGenre().equalsIgnoreCase(genre.trim()))
                .filter(movie -> language == null || language.isBlank() || movie.getLanguage().equalsIgnoreCase(language.trim()))
                .toList();
    }

    @Transactional(readOnly = true)
    public Movie get(Long id) { return movies.findById(id).orElseThrow(() -> new IllegalArgumentException("Movie not found.")); }

    @Transactional
    public Movie create(MovieRequest request) { return movies.save(new Movie(request.title().trim(), request.genre().trim(),
            request.language().trim(), request.synopsis().trim(), request.posterUrl(), request.durationMinutes(),
            request.releaseDate() == null ? LocalDate.now() : request.releaseDate(), request.certificate(), request.active())); }

    @Transactional
    public Movie update(Long id, MovieRequest request) { Movie movie = get(id); movie.update(request); return movie; }

    @Transactional
    public void archive(Long id) { Movie movie = get(id); movie.update(new MovieRequest(movie.getTitle(), movie.getGenre(), movie.getLanguage(),
            movie.getSynopsis(), movie.getPosterUrl(), movie.getDurationMinutes(), movie.getReleaseDate(), movie.getCertificate(), false)); }
}
