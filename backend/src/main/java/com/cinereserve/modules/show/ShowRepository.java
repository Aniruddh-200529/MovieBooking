package com.cinereserve.modules.show;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ShowRepository extends JpaRepository<MovieShow,Long> {
    long countByActiveTrueAndStartsAtAfter(LocalDateTime now);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select show from MovieShow show where show.id=:id")
    Optional<MovieShow> findLockedById(@Param("id") Long id);
    boolean existsByScreenIdAndStartsAtLessThanAndEndsAtGreaterThan(Long screenId,LocalDateTime proposedEnd,LocalDateTime proposedStart);
    boolean existsByScreenIdAndStartsAtLessThanAndEndsAtGreaterThanAndIdNot(Long screenId,LocalDateTime proposedEnd,LocalDateTime proposedStart,Long id);
    List<MovieShow> findByActiveTrueAndStartsAtAfterOrderByStartsAtAsc(LocalDateTime now);
    List<MovieShow> findByActiveTrueAndMovieIdAndStartsAtAfterOrderByStartsAtAsc(Long movieId,LocalDateTime now);
    List<MovieShow> findByActiveTrueAndTheatreIdAndStartsAtAfterOrderByStartsAtAsc(Long theatreId,LocalDateTime now);
    List<MovieShow> findAllByOrderByStartsAtAsc();
    List<MovieShow> findByCancellationStatusOrderByCancellationStartedAtAsc(ShowCancellationStatus status);
}
