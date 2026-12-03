package com.cinereserve.modules.ticket;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/tickets")
public class TicketController {
    private final TicketService service;public TicketController(TicketService service){this.service=service;}
    @GetMapping("/bookings/{reference}") public List<TicketView> get(@PathVariable String reference,@AuthenticationPrincipal UserDetails user){return service.get(reference,user.getUsername());}
    @PostMapping("/validate") @PreAuthorize("hasRole('ADMIN')") public TicketValidationView validate(@Valid @RequestBody TicketValidationRequest request){return service.validate(request.verificationCode());}
}
