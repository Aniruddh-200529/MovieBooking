package com.cinereserve.modules.payment;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<PaymentTransaction,Long> {
    Optional<PaymentTransaction> findByBookingReferenceAndIdempotencyKey(String bookingReference,String idempotencyKey);
    List<PaymentTransaction> findByBookingReferenceOrderByCreatedAtDesc(String bookingReference);
    Optional<PaymentTransaction> findFirstByBookingReferenceAndTypeAndStatusOrderByCreatedAtDesc(String bookingReference,PaymentType type,PaymentStatus status);
    Optional<PaymentTransaction> findFirstByParentTransactionIdAndTypeAndStatusOrderByCreatedAtDesc(Long parentTransactionId,PaymentType type,PaymentStatus status);
}
