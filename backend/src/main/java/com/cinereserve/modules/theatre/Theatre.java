package com.cinereserve.modules.theatre;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "theatres")
public class Theatre {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 140) private String name;
    @Column(nullable = false, length = 100) private String city;
    @Column(nullable = false, length = 240) private String address;
    @Column(nullable = false) private boolean active = true;
    protected Theatre() {}
    public Theatre(String name, String city, String address) { this.name = name; this.city = city; this.address = address; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getAddress() { return address; }
    public boolean isActive() { return active; }
    public void update(TheatreRequest request) { name=request.name().trim(); city=request.city().trim(); address=request.address().trim(); active=request.active(); }
}
