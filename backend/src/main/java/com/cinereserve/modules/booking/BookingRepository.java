package com.cinereserve.modules.booking;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking,Long> {
    Optional<Booking> findByReferenceAndUserEmail(String reference,String userEmail);
    Optional<Booking> findByReference(String reference);
    Optional<Booking> findByUserEmailAndIdempotencyKey(String userEmail,String idempotencyKey);
    List<Booking> findByUserEmailOrderByCreatedAtDesc(String userEmail);
    long countByStatus(BookingStatus status);
    List<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
