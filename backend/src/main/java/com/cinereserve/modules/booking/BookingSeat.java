package com.cinereserve.modules.booking;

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

@Entity @Table(name="booking_seats",uniqueConstraints=@UniqueConstraint(name="uk_booking_show_seat",columnNames={"bookingId","showSeatId"}))
public class BookingSeat {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long bookingId;
    @Column(nullable=false) private Long showSeatId;
    @Column(nullable=false,length=4) private String rowLabel;
    @Column(nullable=false) private int seatNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private ScreenSeat.Category category;
    @Column(nullable=false) private long pricePaise;
    protected BookingSeat() {}
    public BookingSeat(Long bookingId,Long showSeatId,String rowLabel,int seatNumber,ScreenSeat.Category category,long pricePaise){this.bookingId=bookingId;this.showSeatId=showSeatId;this.rowLabel=rowLabel;this.seatNumber=seatNumber;this.category=category;this.pricePaise=pricePaise;}
    public Long getId(){return id;} public Long getBookingId(){return bookingId;} public Long getShowSeatId(){return showSeatId;} public String getRowLabel(){return rowLabel;} public int getSeatNumber(){return seatNumber;} public ScreenSeat.Category getCategory(){return category;} public long getPricePaise(){return pricePaise;}
}
