package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.service.ApplicationService;
import com.jobportal.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class TrackingController {

    private final ApplicationService applicationService;
    private final UserService userService;

    public TrackingController(ApplicationService applicationService, UserService userService) {
        this.applicationService = applicationService;
        this.userService = userService;
    }

    @GetMapping("/tracking")
    public String tracking(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        AppUser student = userService.findByEmail(userDetails.getUsername());
        model.addAttribute("applications", applicationService.getApplicationsByStudent(student));
        return "student/applications";
    }
}
