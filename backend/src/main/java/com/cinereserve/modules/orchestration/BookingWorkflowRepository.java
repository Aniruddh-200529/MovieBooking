package com.cinereserve.modules.orchestration;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingWorkflowRepository extends JpaRepository<BookingWorkflow,Long> { Optional<BookingWorkflow> findByBookingReferenceAndUserEmail(String bookingReference,String userEmail); }
