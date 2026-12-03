package com.cinereserve.modules.show;

import com.cinereserve.modules.movie.Movie;
import com.cinereserve.modules.movie.MovieRepository;
import com.cinereserve.modules.theatre.CinemaScreen;
import com.cinereserve.modules.theatre.ScreenRepository;
import com.cinereserve.modules.theatre.ScreenSeatRepository;
import com.cinereserve.modules.theatre.Theatre;
import com.cinereserve.modules.theatre.TheatreRepository;
import java.time.LocalDateTime;
import java.util.List;
import com.cinereserve.common.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShowService {
    private final ShowRepository shows; private final MovieRepository movies; private final TheatreRepository theatres; private final ScreenRepository screens; private final ScreenSeatRepository seats; private final int turnaroundMinutes;
    public ShowService(ShowRepository shows,MovieRepository movies,TheatreRepository theatres,ScreenRepository screens,ScreenSeatRepository seats,@Value("${app.show.turnaround-minutes:20}") int turnaroundMinutes){this.shows=shows;this.movies=movies;this.theatres=theatres;this.screens=screens;this.seats=seats;this.turnaroundMinutes=turnaroundMinutes;}
    @Transactional(readOnly=true) public List<MovieShow> browse(Long movieId,Long theatreId){LocalDateTime now=LocalDateTime.now();if(movieId!=null)return shows.findByActiveTrueAndMovieIdAndStartsAtAfterOrderByStartsAtAsc(movieId,now);if(theatreId!=null)return shows.findByActiveTrueAndTheatreIdAndStartsAtAfterOrderByStartsAtAsc(theatreId,now);return shows.findByActiveTrueAndStartsAtAfterOrderByStartsAtAsc(now);}
    @Transactional(readOnly=true) public MovieShow get(Long id){return shows.findById(id).filter(MovieShow::isActive).orElseThrow(()->new IllegalArgumentException("Show not found."));}
    @Transactional(readOnly=true) public List<MovieShow> adminList(){return shows.findAllByOrderByStartsAtAsc();}
    @Transactional public MovieShow create(ShowRequest request){var movie=movie(request.movieId());screen(request.theatreId(),request.screenId());var end=ends(request.startsAt(),movie);if(shows.existsByScreenIdAndStartsAtLessThanAndEndsAtGreaterThan(request.screenId(),end,request.startsAt()))throw new ConflictException("This screen already has a show during that time.");return shows.save(new MovieShow(movie.getId(),request.theatreId(),request.screenId(),request.startsAt(),end,request.standardPricePaise(),request.premiumPricePaise(),request.reclinerPricePaise()));}
    @Transactional public MovieShow update(Long id,ShowRequest request){MovieShow show=shows.findLockedById(id).orElseThrow(()->new IllegalArgumentException("Show not found."));if(show.getCancellationStatus()!=ShowCancellationStatus.SCHEDULED)throw new ConflictException("A show cancellation has started and this show can no longer be edited.");if(!request.active())throw new ConflictException("Use the show cancellation action to cancel a scheduled show.");var movie=movie(request.movieId());screen(request.theatreId(),request.screenId());var end=ends(request.startsAt(),movie);if(shows.existsByScreenIdAndStartsAtLessThanAndEndsAtGreaterThanAndIdNot(request.screenId(),end,request.startsAt(),id))throw new ConflictException("This screen already has a show during that time.");show.update(request,end);return show;}
    private Movie movie(Long id){return movies.findById(id).filter(Movie::isActive).orElseThrow(()->new IllegalArgumentException("Active movie not found."));}
    private void screen(Long theatreId,Long screenId){theatres.findById(theatreId).filter(Theatre::isActive).orElseThrow(()->new IllegalArgumentException("Active theatre not found."));CinemaScreen screen=screens.findLockedById(screenId).filter(CinemaScreen::isActive).orElseThrow(()->new IllegalArgumentException("Active screen not found."));if(!screen.getTheatreId().equals(theatreId))throw new IllegalArgumentException("The selected screen does not belong to this theatre.");if(seats.countByScreenIdAndActiveTrue(screenId)==0)throw new IllegalArgumentException("Add a seat layout to this screen before scheduling a show.");}
    private LocalDateTime ends(LocalDateTime startsAt,Movie movie){return startsAt.plusMinutes(movie.getDurationMinutes()+turnaroundMinutes);}
}
