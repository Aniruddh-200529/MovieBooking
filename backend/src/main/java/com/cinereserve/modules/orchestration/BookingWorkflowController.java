package com.cinereserve.modules.orchestration;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/checkout")
public class BookingWorkflowController {
    private final BookingWorkflowOrchestrator workflows;public BookingWorkflowController(BookingWorkflowOrchestrator workflows){this.workflows=workflows;}
    @PostMapping("/bookings/{reference}") public CheckoutView checkout(@PathVariable String reference,@Valid @RequestBody CheckoutRequest request,@AuthenticationPrincipal UserDetails user){return workflows.checkout(reference,user.getUsername(),request.scenario());}
    @PostMapping("/bookings/{reference}/cancel") public CheckoutView cancel(@PathVariable String reference,@AuthenticationPrincipal UserDetails user){return workflows.cancel(reference,user.getUsername());}
}
