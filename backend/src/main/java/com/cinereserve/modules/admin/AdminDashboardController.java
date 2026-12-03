package com.cinereserve.modules.admin;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController @RequestMapping("/api/admin") @PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {
    private final AdminDashboardService service;public AdminDashboardController(AdminDashboardService service){this.service=service;}
    @GetMapping("/dashboard") public AdminDashboardView dashboard(){return service.dashboard();}
}
