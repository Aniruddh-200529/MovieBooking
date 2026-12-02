package com.cinereserve.modules.theatre;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TheatreService {
    private final TheatreRepository theatres; private final ScreenRepository screens; private final ScreenSeatRepository seats;
    public TheatreService(TheatreRepository theatres,ScreenRepository screens,ScreenSeatRepository seats){this.theatres=theatres;this.screens=screens;this.seats=seats;}
    @Transactional(readOnly=true) public List<Theatre> browse(){return theatres.findByActiveTrueOrderByCityAscNameAsc();}
    @Transactional(readOnly=true) public Theatre getTheatre(Long id){return theatres.findById(id).filter(Theatre::isActive).orElseThrow(()->new IllegalArgumentException("Theatre not found."));}
    @Transactional public Theatre create(TheatreRequest request){return theatres.save(new Theatre(request.name().trim(),request.city().trim(),request.address().trim()));}
    @Transactional public Theatre update(Long id,TheatreRequest request){Theatre theatre=theatres.findById(id).orElseThrow(()->new IllegalArgumentException("Theatre not found."));theatre.update(request);return theatre;}
    @Transactional(readOnly=true) public List<CinemaScreen> screens(Long theatreId){getTheatre(theatreId);return screens.findByTheatreIdAndActiveTrueOrderByName(theatreId);}
    @Transactional public CinemaScreen createScreen(Long theatreId,ScreenRequest request){getTheatre(theatreId);return screens.save(new CinemaScreen(theatreId,request.name().trim()));}
    @Transactional(readOnly=true) public List<ScreenSeat> seats(Long theatreId,Long screenId){screen(theatreId,screenId);return seats.findByScreenIdAndActiveTrueOrderByRowLabelAscSeatNumberAsc(screenId);}
    @Transactional public List<ScreenSeat> createLayout(Long theatreId,Long screenId,SeatLayoutRequest request){
        screen(theatreId,screenId,true); if(seats.countByScreenIdAndActiveTrue(screenId)>0)throw new IllegalArgumentException("A seat layout already exists for this screen.");
        var rows=request.rows().stream().map(row->row.label().trim().toUpperCase()).toList();
        if(rows.stream().distinct().count()!=rows.size())throw new IllegalArgumentException("Seat row labels must be unique.");
        var generated=request.rows().stream().flatMap(row->java.util.stream.IntStream.rangeClosed(1,row.seats()).mapToObj(number->new ScreenSeat(screenId,row.label().trim().toUpperCase(),number,row.category()==null?ScreenSeat.Category.STANDARD:row.category()))).toList();
        return seats.saveAll(generated);
    }
    private CinemaScreen screen(Long theatreId,Long screenId){return screen(theatreId,screenId,false);}
    private CinemaScreen screen(Long theatreId,Long screenId,boolean lock){getTheatre(theatreId);var candidate=lock?screens.findLockedById(screenId):screens.findById(screenId);return candidate.filter(s->s.getTheatreId().equals(theatreId)&&s.isActive()).orElseThrow(()->new IllegalArgumentException("Screen not found for this theatre."));}
}
