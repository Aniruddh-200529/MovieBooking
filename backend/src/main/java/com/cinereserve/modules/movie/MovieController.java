package com.cinereserve.modules.movie;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/movies")
public class MovieController {
    private final MovieService service;
    public MovieController(MovieService service) { this.service = service; }

    @GetMapping public List<Movie> browse(@RequestParam(required = false) String q,
            @RequestParam(required = false) String genre, @RequestParam(required = false) String language) {
        return service.browse(q, genre, language);
    }
    @GetMapping("/{id}") public Movie get(@PathVariable Long id) { return service.get(id); }
    @PostMapping @PreAuthorize("hasRole('ADMIN')") public Movie create(@Valid @RequestBody MovieRequest request) { return service.create(request); }
    @PutMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public Movie update(@PathVariable Long id, @Valid @RequestBody MovieRequest request) { return service.update(id, request); }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')") public void archive(@PathVariable Long id) { service.archive(id); }
}
