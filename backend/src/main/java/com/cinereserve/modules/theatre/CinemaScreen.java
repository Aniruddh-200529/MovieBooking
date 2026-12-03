package com.cinereserve.modules.theatre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name="cinema_screens")
public class CinemaScreen {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long theatreId;
    @Column(nullable=false,length=80) private String name;
    @Column(nullable=false) private boolean active=true;
    protected CinemaScreen() {}
    public CinemaScreen(Long theatreId,String name) { this.theatreId=theatreId; this.name=name; }
    public Long getId(){return id;} public Long getTheatreId(){return theatreId;} public String getName(){return name;} public boolean isActive(){return active;}
}
