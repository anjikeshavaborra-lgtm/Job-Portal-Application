package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.service.DashboardService;
import com.jobportal.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;
    private final UserService userService;

    public DashboardController(DashboardService dashboardService, UserService userService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
    }

    @GetMapping("/student")
    @PreAuthorize("hasRole('STUDENT')")
    public String studentDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        AppUser user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("dashboard", dashboardService.getStudentDashboard(user));
        return "student/dashboard";
    }

    @GetMapping("/employer")
    @PreAuthorize("hasRole('EMPLOYER')")
    public String employerDashboard(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        AppUser user = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("dashboard", dashboardService.getEmployerDashboard(user));
        return "employer/dashboard";
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public String adminDashboard(Model model) {
        model.addAttribute("dashboard", dashboardService.getAdminDashboard());
        return "admin/dashboard";
    }
}
