package com.cinereserve.modules.show;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShowRepository extends JpaRepository<MovieShow,Long> {
    boolean existsByScreenIdAndStartsAtLessThanAndEndsAtGreaterThan(Long screenId,LocalDateTime proposedEnd,LocalDateTime proposedStart);
    boolean existsByScreenIdAndStartsAtLessThanAndEndsAtGreaterThanAndIdNot(Long screenId,LocalDateTime proposedEnd,LocalDateTime proposedStart,Long id);
    List<MovieShow> findByActiveTrueAndStartsAtAfterOrderByStartsAtAsc(LocalDateTime now);
    List<MovieShow> findByActiveTrueAndMovieIdAndStartsAtAfterOrderByStartsAtAsc(Long movieId,LocalDateTime now);
    List<MovieShow> findByActiveTrueAndTheatreIdAndStartsAtAfterOrderByStartsAtAsc(Long theatreId,LocalDateTime now);
}
