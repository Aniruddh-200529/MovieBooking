package com.cinereserve.modules.payment;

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

@RestController @RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService service; public PaymentController(PaymentService service){this.service=service;}
    @PostMapping("/bookings/{reference}") public PaymentView pay(@PathVariable String reference,@RequestHeader("Idempotency-Key") String key,@Valid @RequestBody PaymentRequest request,@AuthenticationPrincipal UserDetails user){return service.pay(reference,user.getUsername(),key,request.scenario());}
    @GetMapping("/bookings/{reference}") public List<PaymentView> history(@PathVariable String reference,@AuthenticationPrincipal UserDetails user){return service.history(reference,user.getUsername());}
}
