package com.cinereserve.modules.seat;

import com.cinereserve.modules.theatre.ScreenSeat;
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

@Entity @Table(name="show_seats",uniqueConstraints=@UniqueConstraint(name="uk_show_seat",columnNames={"showId","screenSeatId"}))
public class ShowSeat {
    public enum Status { AVAILABLE, LOCKED, BOOKED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long showId;
    @Column(nullable=false) private Long screenSeatId;
    @Column(nullable=false,length=4) private String rowLabel;
    @Column(nullable=false) private int seatNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ScreenSeat.Category category;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private Status status=Status.AVAILABLE;
    @Column(nullable=false) private long pricePaise;
    private String lockedByEmail;
    private LocalDateTime lockedUntil;
    private Long bookingId;
    protected ShowSeat() {}
    public ShowSeat(Long showId,ScreenSeat seat,long pricePaise){this.showId=showId;this.screenSeatId=seat.getId();this.rowLabel=seat.getRowLabel();this.seatNumber=seat.getSeatNumber();this.category=seat.getCategory();this.pricePaise=pricePaise;}
    public Long getId(){return id;} public Long getShowId(){return showId;} public Long getScreenSeatId(){return screenSeatId;} public String getRowLabel(){return rowLabel;} public int getSeatNumber(){return seatNumber;} public ScreenSeat.Category getCategory(){return category;} public Status getStatus(){return status;} public long getPricePaise(){return pricePaise;} public LocalDateTime getLockedUntil(){return lockedUntil;} public Long getBookingId(){return bookingId;}
    public boolean isHeldBy(String email,LocalDateTime now){return status==Status.LOCKED&&email.equals(lockedByEmail)&&lockedUntil!=null&&lockedUntil.isAfter(now);}
    public boolean isExpired(LocalDateTime now){return status==Status.LOCKED&&(lockedUntil==null||!lockedUntil.isAfter(now));}
    public boolean isLockedByOther(String email,LocalDateTime now){return status==Status.LOCKED&&!isExpired(now)&&!email.equals(lockedByEmail);}
    public void lock(String email,LocalDateTime until){status=Status.LOCKED;lockedByEmail=email;lockedUntil=until;}
    public void release(){if(status!=Status.BOOKED){status=Status.AVAILABLE;lockedByEmail=null;lockedUntil=null;}}
    public void book(Long bookingId,String email,LocalDateTime now){if(!isHeldBy(email,now))throw new IllegalArgumentException("Your seat hold expired. Please select the seats again.");status=Status.BOOKED;this.bookingId=bookingId;lockedByEmail=null;lockedUntil=null;}
    public void cancelBooking(){if(status==Status.BOOKED){status=Status.AVAILABLE;bookingId=null;}}
}
