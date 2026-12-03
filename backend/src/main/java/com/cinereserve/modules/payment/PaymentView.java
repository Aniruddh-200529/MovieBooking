package com.cinereserve.modules.payment;

import java.time.LocalDateTime;

public record PaymentView(String bookingReference,String paymentReference,PaymentType type,PaymentStatus status,
        long amountPaise,String providerCode,String failureReason,LocalDateTime createdAt,LocalDateTime completedAt) {
    static PaymentView from(PaymentTransaction payment){return new PaymentView(payment.getBookingReference(),payment.getPaymentReference(),payment.getType(),payment.getStatus(),payment.getAmountPaise(),payment.getProviderCode(),payment.getFailureReason(),payment.getCreatedAt(),payment.getCompletedAt());}
}
