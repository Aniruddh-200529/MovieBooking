package com.cinereserve.modules.movie;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovieRepository extends JpaRepository<Movie, Long> {
    long countByActiveTrue();
    List<Movie> findByActiveTrueOrderByReleaseDateDesc();
    List<Movie> findByActiveTrueAndTitleContainingIgnoreCaseOrderByTitle(String title);
}
