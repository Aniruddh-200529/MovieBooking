package com.cinereserve.modules.booking;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking,Long> {
    Optional<Booking> findByReferenceAndUserEmail(String reference,String userEmail);
    Optional<Booking> findByReference(String reference);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select booking from Booking booking where booking.reference=:reference and booking.userEmail=:email")
    Optional<Booking> findLockedByReferenceAndUserEmail(@Param("reference") String reference,@Param("email") String email);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select booking from Booking booking where booking.reference=:reference")
    Optional<Booking> findLockedByReference(@Param("reference") String reference);
    Optional<Booking> findByUserEmailAndIdempotencyKey(String userEmail,String idempotencyKey);
    List<Booking> findByUserEmailOrderByCreatedAtDesc(String userEmail);
    List<Booking> findByShowIdAndStatusInOrderByCreatedAtAsc(Long showId,java.util.Collection<BookingStatus> statuses);
    long countByShowIdAndStatusIn(Long showId,java.util.Collection<BookingStatus> statuses);
    long countByStatus(BookingStatus status);
    List<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<Booking> findTop100ByStatusAndExpiresAtBeforeOrderByExpiresAtAsc(BookingStatus status,LocalDateTime cutoff);
}
