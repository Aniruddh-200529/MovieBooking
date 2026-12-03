package com.cinereserve.modules.seat;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/shows/{showId}/seats")
public class SeatController {
    private final SeatService service; public SeatController(SeatService service){this.service=service;}
    @GetMapping public List<ShowSeatView> getSeats(@PathVariable Long showId,@AuthenticationPrincipal UserDetails user){return service.getSeats(showId,user==null?null:user.getUsername());}
    @PostMapping("/lock") public List<ShowSeatView> lock(@PathVariable Long showId,@Valid @RequestBody SeatLockRequest request,@AuthenticationPrincipal UserDetails user){return service.lock(showId,request.seatIds(),user.getUsername());}
    @DeleteMapping("/lock") public void release(@PathVariable Long showId,@Valid @RequestBody SeatLockRequest request,@AuthenticationPrincipal UserDetails user){service.release(showId,request.seatIds(),user.getUsername());}
}
