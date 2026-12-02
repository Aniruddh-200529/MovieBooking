package com.cinereserve.modules.booking;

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

@Entity @Table(name="bookings",uniqueConstraints={@UniqueConstraint(name="uk_booking_reference",columnNames="reference"),@UniqueConstraint(name="uk_booking_idempotency",columnNames={"userEmail","idempotencyKey"})})
public class Booking {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=36) private String reference;
    @Column(nullable=false,length=190) private String userEmail;
    @Column(nullable=false) private Long showId;
    @Column(nullable=false) private long totalPaise;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private BookingStatus status=BookingStatus.PENDING_PAYMENT;
    @Column(nullable=false,length=100) private String idempotencyKey;
    @Column(nullable=false,length=64) private String requestFingerprint;
    @Column(nullable=false) private LocalDateTime createdAt;
    @Column(nullable=false) private LocalDateTime expiresAt;
    private LocalDateTime confirmedAt;
    protected Booking() {}
    public Booking(String reference,String userEmail,Long showId,long totalPaise,String idempotencyKey,String requestFingerprint,LocalDateTime expiresAt){this.reference=reference;this.userEmail=userEmail;this.showId=showId;this.totalPaise=totalPaise;this.idempotencyKey=idempotencyKey;this.requestFingerprint=requestFingerprint;this.createdAt=LocalDateTime.now();this.expiresAt=expiresAt;}
    public Long getId(){return id;} public String getReference(){return reference;} public String getUserEmail(){return userEmail;} public Long getShowId(){return showId;} public long getTotalPaise(){return totalPaise;} public BookingStatus getStatus(){return status;} public String getIdempotencyKey(){return idempotencyKey;} public String getRequestFingerprint(){return requestFingerprint;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getExpiresAt(){return expiresAt;} public LocalDateTime getConfirmedAt(){return confirmedAt;}
    public void confirm(){if(status!=BookingStatus.PENDING_PAYMENT)throw new IllegalArgumentException("Only a pending booking can be confirmed.");if(!expiresAt.isAfter(LocalDateTime.now()))throw new IllegalArgumentException("The booking hold expired.");status=BookingStatus.CONFIRMED;confirmedAt=LocalDateTime.now();}
    public void failPayment(){if(status==BookingStatus.PENDING_PAYMENT)status=BookingStatus.PAYMENT_FAILED;}
    public void cancel(){if(status==BookingStatus.PENDING_PAYMENT)status=BookingStatus.CANCELLED;}
    public void cancelConfirmed(){if(status!=BookingStatus.CONFIRMED)throw new IllegalArgumentException("Only a confirmed booking can be cancelled.");status=BookingStatus.CANCELLED;}
    public void expire(){if(status==BookingStatus.PENDING_PAYMENT)status=BookingStatus.EXPIRED;}
}
