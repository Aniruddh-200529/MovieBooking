package com.cinereserve.modules.notification;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;public NotificationController(NotificationService service){this.service=service;}
    @GetMapping public List<NotificationView> inbox(@AuthenticationPrincipal UserDetails user){return service.inbox(user.getUsername());}
    @PatchMapping("/{id}/read") public void read(@PathVariable @NotNull Long id,@AuthenticationPrincipal UserDetails user){service.markRead(id,user.getUsername());}
}
