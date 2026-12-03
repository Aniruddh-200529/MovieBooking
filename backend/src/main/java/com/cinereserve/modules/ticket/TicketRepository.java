package com.cinereserve.modules.ticket;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<MovieTicket,Long> {
    List<MovieTicket> findByBookingReferenceAndUserEmailOrderByRowLabelAscSeatNumberAsc(String bookingReference,String userEmail);
    Optional<MovieTicket> findByVerificationCode(String code);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select ticket from MovieTicket ticket where ticket.verificationCode=:code")
    Optional<MovieTicket> findLockedByVerificationCode(@Param("code") String code);
    boolean existsByBookingReference(String bookingReference);
    List<MovieTicket> findByBookingReferenceAndUserEmail(String bookingReference,String userEmail);
}
