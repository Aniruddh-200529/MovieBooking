package com.cinereserve.modules.ticket;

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

@Entity @Table(name="tickets",uniqueConstraints={@UniqueConstraint(name="uk_ticket_reference",columnNames="ticketReference"),@UniqueConstraint(name="uk_ticket_code",columnNames="verificationCode"),@UniqueConstraint(name="uk_ticket_booking_seat",columnNames={"bookingReference","showSeatId"})})
public class MovieTicket {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,length=36) private String ticketReference;
    @Column(nullable=false,length=64) private String verificationCode;
    @Column(nullable=false,length=36) private String bookingReference;
    @Column(nullable=false,length=190) private String userEmail;
    @Column(nullable=false) private Long showId;
    @Column(nullable=false) private Long showSeatId;
    @Column(nullable=false,length=4) private String rowLabel;
    @Column(nullable=false) private int seatNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=12) private TicketStatus status=TicketStatus.ACTIVE;
    @Column(nullable=false) private LocalDateTime issuedAt=LocalDateTime.now();
    private LocalDateTime scannedAt;
    protected MovieTicket() {}
    public MovieTicket(String ticketReference,String verificationCode,String bookingReference,String userEmail,Long showId,Long showSeatId,String rowLabel,int seatNumber){this.ticketReference=ticketReference;this.verificationCode=verificationCode;this.bookingReference=bookingReference;this.userEmail=userEmail;this.showId=showId;this.showSeatId=showSeatId;this.rowLabel=rowLabel;this.seatNumber=seatNumber;this.issuedAt=LocalDateTime.now();}
    public Long getId(){return id;} public String getTicketReference(){return ticketReference;} public String getVerificationCode(){return verificationCode;} public String getBookingReference(){return bookingReference;} public String getUserEmail(){return userEmail;} public Long getShowId(){return showId;} public Long getShowSeatId(){return showSeatId;} public String getRowLabel(){return rowLabel;} public int getSeatNumber(){return seatNumber;} public TicketStatus getStatus(){return status;} public LocalDateTime getIssuedAt(){return issuedAt;} public LocalDateTime getScannedAt(){return scannedAt;}
    public void markScanned(){if(status!=TicketStatus.ACTIVE)throw new IllegalArgumentException("Ticket has already been used or voided.");status=TicketStatus.SCANNED;scannedAt=LocalDateTime.now();}
    public void voidTicket(){if(status==TicketStatus.ACTIVE)status=TicketStatus.VOID;}
}
