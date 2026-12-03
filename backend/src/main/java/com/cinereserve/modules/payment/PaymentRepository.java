package com.cinereserve.modules.payment;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRepository extends JpaRepository<PaymentTransaction,Long> {
    Optional<PaymentTransaction> findByBookingReferenceAndIdempotencyKey(String bookingReference,String idempotencyKey);
    List<PaymentTransaction> findByBookingReferenceOrderByCreatedAtDesc(String bookingReference);
    Optional<PaymentTransaction> findFirstByBookingReferenceAndTypeAndStatusOrderByCreatedAtDesc(String bookingReference,PaymentType type,PaymentStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select payment from PaymentTransaction payment where payment.bookingReference=:reference and payment.type=:type and payment.status=:status order by payment.createdAt desc")
    Optional<PaymentTransaction> findLockedCharge(@Param("reference") String reference,@Param("type") PaymentType type,@Param("status") PaymentStatus status);
    Optional<PaymentTransaction> findFirstByParentTransactionIdAndTypeAndStatusOrderByCreatedAtDesc(Long parentTransactionId,PaymentType type,PaymentStatus status);
    long countByStatus(PaymentStatus status);
    @Query("select coalesce(sum(payment.amountPaise),0) from PaymentTransaction payment where payment.type=:type and payment.status=:status")
    long totalAmountPaise(@Param("type") PaymentType type,@Param("status") PaymentStatus status);
}
