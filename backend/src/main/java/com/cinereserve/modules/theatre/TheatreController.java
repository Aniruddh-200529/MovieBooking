package com.cinereserve.modules.theatre;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/theatres")
public class TheatreController {
    private final TheatreService service; public TheatreController(TheatreService service){this.service=service;}
    @GetMapping public List<Theatre> browse(){return service.browse();}
    @GetMapping("/{theatreId}/screens") public List<CinemaScreen> screens(@PathVariable Long theatreId){return service.screens(theatreId);}
    @GetMapping("/{theatreId}/screens/{screenId}/seats") public List<ScreenSeat> seats(@PathVariable Long theatreId,@PathVariable Long screenId){return service.seats(theatreId,screenId);}
    @PostMapping @PreAuthorize("hasRole('ADMIN')") public Theatre create(@Valid @RequestBody TheatreRequest request){return service.create(request);}
    @PutMapping("/{theatreId}") @PreAuthorize("hasRole('ADMIN')") public Theatre update(@PathVariable Long theatreId,@Valid @RequestBody TheatreRequest request){return service.update(theatreId,request);}
    @PostMapping("/{theatreId}/screens") @PreAuthorize("hasRole('ADMIN')") public CinemaScreen createScreen(@PathVariable Long theatreId,@Valid @RequestBody ScreenRequest request){return service.createScreen(theatreId,request);}
    @PostMapping("/{theatreId}/screens/{screenId}/seats") @PreAuthorize("hasRole('ADMIN')") public List<ScreenSeat> createLayout(@PathVariable Long theatreId,@PathVariable Long screenId,@Valid @RequestBody SeatLayoutRequest request){return service.createLayout(theatreId,screenId,request);}
}
