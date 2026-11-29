package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.model.ApplicationStatus;
import com.jobportal.service.ApplicationService;
import com.jobportal.service.UserService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/employer/applications")
public class EmployerApplicationController {

    private final ApplicationService applicationService;
    private final UserService userService;

    public EmployerApplicationController(ApplicationService applicationService, UserService userService) {
        this.applicationService = applicationService;
        this.userService = userService;
    }

    @PostMapping("/{id}/status")
    public String updateStatus(@PathVariable Long id,
                               @RequestParam ApplicationStatus status,
                               @AuthenticationPrincipal UserDetails userDetails,
                               RedirectAttributes redirectAttributes) {
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        var application = applicationService.updateStatus(id, status, employer);
        redirectAttributes.addFlashAttribute("statusSuccess", "Application status updated.");
        return "redirect:/employer/jobs/" + application.getJob().getId() + "/applicants";
    }
}
