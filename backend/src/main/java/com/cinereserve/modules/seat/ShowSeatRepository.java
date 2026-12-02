package com.cinereserve.modules.seat;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowSeatRepository extends JpaRepository<ShowSeat,Long> {
    long countByShowId(Long showId);
    List<ShowSeat> findByShowIdOrderByRowLabelAscSeatNumberAsc(Long showId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select seat from ShowSeat seat where seat.showId=:showId and seat.id in :ids order by seat.id")
    List<ShowSeat> lockSeats(@Param("showId") Long showId,@Param("ids") Collection<Long> ids);
    List<ShowSeat> findByStatusAndLockedUntilBefore(ShowSeat.Status status,LocalDateTime cutoff);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select seat from ShowSeat seat where seat.showId=:showId and seat.bookingId=:bookingId")
    List<ShowSeat> lockBookedSeats(@Param("showId") Long showId,@Param("bookingId") Long bookingId);
}
