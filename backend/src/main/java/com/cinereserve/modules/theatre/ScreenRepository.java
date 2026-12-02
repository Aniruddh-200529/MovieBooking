package com.cinereserve.modules.theatre;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ScreenRepository extends JpaRepository<CinemaScreen,Long> {
    List<CinemaScreen> findByTheatreIdAndActiveTrueOrderByName(Long theatreId);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select screen from CinemaScreen screen where screen.id=:id")
    Optional<CinemaScreen> findLockedById(@Param("id") Long id);
}
