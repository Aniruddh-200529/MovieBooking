package com.cinereserve.modules.booking;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service; public BookingController(BookingService service){this.service=service;}
    @PostMapping public BookingView create(@Valid @RequestBody BookingRequest request,@RequestHeader("Idempotency-Key") String idempotencyKey,@AuthenticationPrincipal UserDetails user){return service.create(request,user.getUsername(),idempotencyKey);}
    @GetMapping public List<BookingView> history(@AuthenticationPrincipal UserDetails user){return service.history(user.getUsername());}
    @GetMapping("/{reference}") public BookingView get(@PathVariable String reference,@AuthenticationPrincipal UserDetails user){return service.get(reference,user.getUsername());}
}
