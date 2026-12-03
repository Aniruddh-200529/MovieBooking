package com.cinereserve.modules.payment;

import com.cinereserve.common.ConflictException;
import com.cinereserve.modules.booking.BookingService;
import com.cinereserve.modules.booking.BookingStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments; private final PaymentProvider provider; private final BookingService bookings;
    public PaymentService(PaymentRepository payments,PaymentProvider provider,BookingService bookings){this.payments=payments;this.provider=provider;this.bookings=bookings;}

    @Transactional
    public PaymentView pay(String bookingReference,String email,String idempotencyKey,PaymentScenario scenario){
        if(idempotencyKey==null||idempotencyKey.isBlank()||idempotencyKey.length()>100)throw new IllegalArgumentException("A valid Idempotency-Key header is required.");
        if(scenario==null)throw new IllegalArgumentException("Choose a payment scenario.");
        var booking=bookings.lockForPayment(bookingReference,email);
        var existing=payments.findByBookingReferenceAndIdempotencyKey(bookingReference,idempotencyKey);
        if(existing.isPresent())return PaymentView.from(existing.get());
        if(booking.status()!=BookingStatus.PENDING_PAYMENT)throw new ConflictException("This booking is not waiting for payment.");
        if(!booking.expiresAt().isAfter(LocalDateTime.now()))throw new ConflictException("The seat hold expired before payment started.");
        String paymentRef=UUID.randomUUID().toString();
        PaymentTransaction payment=payments.saveAndFlush(new PaymentTransaction(bookingReference,idempotencyKey,paymentRef,PaymentType.CHARGE,booking.totalPaise(),provider.code(),null));
        PaymentProvider.ChargeResult result=provider.charge(paymentRef,booking.totalPaise(),scenario);
        if(result.successful())payment.succeed();else payment.fail(result.failureReason());
        return PaymentView.from(payment);
    }

    @Transactional(readOnly=true)
    public List<PaymentView> history(String bookingReference,String email){bookings.get(bookingReference,email);return payments.findByBookingReferenceOrderByCreatedAtDesc(bookingReference).stream().map(PaymentView::from).toList();}

    @Transactional
    public PaymentView refund(String bookingReference,String email){
        var booking=bookings.get(bookingReference,email);
        var charge=payments.findLockedCharge(bookingReference,PaymentType.CHARGE,PaymentStatus.SUCCEEDED)
                .or(()->payments.findLockedCharge(bookingReference,PaymentType.CHARGE,PaymentStatus.REFUNDED))
                .orElseThrow(()->new ConflictException("There is no successful payment to refund."));
        var existing=payments.findFirstByParentTransactionIdAndTypeAndStatusOrderByCreatedAtDesc(charge.getId(),PaymentType.REFUND,PaymentStatus.SUCCEEDED);
        if(existing.isPresent())return PaymentView.from(existing.get());
        String reference=UUID.randomUUID().toString();PaymentTransaction refund=payments.saveAndFlush(new PaymentTransaction(bookingReference,"refund-"+reference,reference,PaymentType.REFUND,charge.getAmountPaise(),provider.code(),charge.getId()));
        if(provider.refund(reference,charge.getPaymentReference(),charge.getAmountPaise())){refund.succeed();charge.refunded();}else refund.fail("Refund provider rejected the request.");
        return PaymentView.from(refund);
    }

    @Transactional
    public java.util.Optional<PaymentView> refundCapturedIfAny(String bookingReference,String email){
        bookings.get(bookingReference,email);
        boolean captured=payments.findFirstByBookingReferenceAndTypeAndStatusOrderByCreatedAtDesc(bookingReference,PaymentType.CHARGE,PaymentStatus.SUCCEEDED).isPresent()
                ||payments.findFirstByBookingReferenceAndTypeAndStatusOrderByCreatedAtDesc(bookingReference,PaymentType.CHARGE,PaymentStatus.REFUNDED).isPresent();
        return captured?java.util.Optional.of(refund(bookingReference,email)):java.util.Optional.empty();
    }
}
