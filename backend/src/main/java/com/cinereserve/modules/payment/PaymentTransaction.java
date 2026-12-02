package com.cinereserve.modules.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity @Table(name="payment_transactions",uniqueConstraints={@UniqueConstraint(name="uk_payment_reference",columnNames="paymentReference"),@UniqueConstraint(name="uk_payment_idempotency",columnNames={"bookingReference","idempotencyKey"})})
public class PaymentTransaction {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=36) private String bookingReference;
    @Column(nullable=false,length=100) private String idempotencyKey;
    @Column(nullable=false,length=36) private String paymentReference;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) private PaymentType type;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private PaymentStatus status=PaymentStatus.INITIATED;
    @Column(nullable=false) private long amountPaise;
    @Column(nullable=false,length=40) private String providerCode;
    @Column(length=200) private String failureReason;
    @Column(nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
    private LocalDateTime completedAt;
    private Long parentTransactionId;
    protected PaymentTransaction() {}
    public PaymentTransaction(String bookingReference,String idempotencyKey,String paymentReference,PaymentType type,long amountPaise,String providerCode,Long parentTransactionId){this.bookingReference=bookingReference;this.idempotencyKey=idempotencyKey;this.paymentReference=paymentReference;this.type=type;this.amountPaise=amountPaise;this.providerCode=providerCode;this.parentTransactionId=parentTransactionId;this.createdAt=LocalDateTime.now();}
    public Long getId(){return id;} public String getBookingReference(){return bookingReference;} public String getIdempotencyKey(){return idempotencyKey;} public String getPaymentReference(){return paymentReference;} public PaymentType getType(){return type;} public PaymentStatus getStatus(){return status;} public long getAmountPaise(){return amountPaise;} public String getProviderCode(){return providerCode;} public String getFailureReason(){return failureReason;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getCompletedAt(){return completedAt;} public Long getParentTransactionId(){return parentTransactionId;}
    public void succeed(){status=PaymentStatus.SUCCEEDED;completedAt=LocalDateTime.now();}
    public void fail(String reason){status=PaymentStatus.FAILED;failureReason=reason;completedAt=LocalDateTime.now();}
    public void refunded(){status=PaymentStatus.REFUNDED;completedAt=LocalDateTime.now();}
}
