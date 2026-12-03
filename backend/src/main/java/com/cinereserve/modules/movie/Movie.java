package com.cinereserve.modules.movie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "movies")
public class Movie {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 160) private String title;
    @Column(nullable = false, length = 80) private String genre;
    @Column(nullable = false, length = 80) private String language;
    @Column(nullable = false, length = 500) private String synopsis;
    @Column(length = 500) private String posterUrl;
    @Column(nullable = false) private int durationMinutes;
    @Column(nullable = false) private LocalDate releaseDate;
    @Column(length = 20) private String certificate;
    @Column(nullable = false) private boolean active = true;
    @Column(nullable = false, updatable = false) private Instant createdAt = Instant.now();

    protected Movie() {}
    public Movie(String title, String genre, String language, String synopsis, String posterUrl,
                 int durationMinutes, LocalDate releaseDate, String certificate, boolean active) {
        this.title = title; this.genre = genre; this.language = language; this.synopsis = synopsis;
        this.posterUrl = posterUrl; this.durationMinutes = durationMinutes; this.releaseDate = releaseDate;
        this.certificate = certificate; this.active = active; this.createdAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public String getLanguage() { return language; }
    public String getSynopsis() { return synopsis; }
    public String getPosterUrl() { return posterUrl; }
    public int getDurationMinutes() { return durationMinutes; }
    public LocalDate getReleaseDate() { return releaseDate; }
    public String getCertificate() { return certificate; }
    public boolean isActive() { return active; }
    public void update(MovieRequest request) {
        title = request.title().trim(); genre = request.genre().trim(); language = request.language().trim();
        synopsis = request.synopsis().trim(); posterUrl = request.posterUrl(); durationMinutes = request.durationMinutes();
        releaseDate = request.releaseDate(); certificate = request.certificate(); active = request.active();
    }
}
