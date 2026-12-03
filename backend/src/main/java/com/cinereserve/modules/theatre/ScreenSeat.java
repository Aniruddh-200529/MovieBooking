package com.cinereserve.modules.theatre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name="screen_seats",uniqueConstraints=@UniqueConstraint(name="uk_screen_row_seat",columnNames={"screenId","rowLabel","seatNumber"}))
public class ScreenSeat {
    public enum Category { STANDARD, PREMIUM, RECLINER }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long screenId;
    @Column(nullable=false,length=4) private String rowLabel;
    @Column(nullable=false) private int seatNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Category category;
    @Column(nullable=false) private boolean active=true;
    protected ScreenSeat() {}
    public ScreenSeat(Long screenId,String rowLabel,int seatNumber,Category category){this.screenId=screenId;this.rowLabel=rowLabel;this.seatNumber=seatNumber;this.category=category;}
    public Long getId(){return id;} public Long getScreenId(){return screenId;} public String getRowLabel(){return rowLabel;} public int getSeatNumber(){return seatNumber;} public Category getCategory(){return category;} public boolean isActive(){return active;}
}
