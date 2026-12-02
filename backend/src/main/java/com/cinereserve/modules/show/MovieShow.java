package com.cinereserve.modules.show;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity @Table(name="movie_shows")
public class MovieShow {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long movieId;
    @Column(nullable=false) private Long theatreId;
    @Column(nullable=false) private Long screenId;
    @Column(nullable=false) private LocalDateTime startsAt;
    @Column(nullable=false) private LocalDateTime endsAt;
    @Column(nullable=false) private long standardPricePaise;
    @Column(nullable=false) private long premiumPricePaise;
    @Column(nullable=false) private long reclinerPricePaise;
    @Column(nullable=false) private boolean active=true;
    protected MovieShow() {}
    public MovieShow(Long movieId,Long theatreId,Long screenId,LocalDateTime startsAt,LocalDateTime endsAt,long standard,long premium,long recliner){this.movieId=movieId;this.theatreId=theatreId;this.screenId=screenId;this.startsAt=startsAt;this.endsAt=endsAt;this.standardPricePaise=standard;this.premiumPricePaise=premium;this.reclinerPricePaise=recliner;}
    public Long getId(){return id;} public Long getMovieId(){return movieId;} public Long getTheatreId(){return theatreId;} public Long getScreenId(){return screenId;} public LocalDateTime getStartsAt(){return startsAt;} public LocalDateTime getEndsAt(){return endsAt;} public long getStandardPricePaise(){return standardPricePaise;} public long getPremiumPricePaise(){return premiumPricePaise;} public long getReclinerPricePaise(){return reclinerPricePaise;} public boolean isActive(){return active;}
    public void update(ShowRequest request,LocalDateTime computedEnd){movieId=request.movieId();theatreId=request.theatreId();screenId=request.screenId();startsAt=request.startsAt();endsAt=computedEnd;standardPricePaise=request.standardPricePaise();premiumPricePaise=request.premiumPricePaise();reclinerPricePaise=request.reclinerPricePaise();active=request.active();}
}
