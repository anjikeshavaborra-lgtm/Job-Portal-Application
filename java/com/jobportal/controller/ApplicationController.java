package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.model.Job;
import com.jobportal.service.ApplicationService;
import com.jobportal.service.JobService;
import com.jobportal.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ApplicationController {

    private static final Logger logger = LoggerFactory.getLogger(ApplicationController.class);

    private final ApplicationService applicationService;
    private final JobService jobService;
    private final UserService userService;

    public ApplicationController(ApplicationService applicationService,
                                  JobService jobService,
                                  UserService userService) {
        this.applicationService = applicationService;
        this.jobService = jobService;
        this.userService = userService;
    }

    @PostMapping("/jobs/{id}/apply")
    public String apply(@PathVariable Long id,
                        @AuthenticationPrincipal UserDetails userDetails,
                        RedirectAttributes redirectAttributes) {
        logger.info("Apply request received for job ID: {} by user: {}", id, userDetails.getUsername());
        
        try {
            AppUser student = userService.findByEmail(userDetails.getUsername());
            logger.info("Found student: {} (ID: {})", student.getEmail(), student.getId());
            
            Job job = jobService.findById(id);
            logger.info("Found job: {} (ID: {})", job.getTitle(), job.getId());

            applicationService.submitApplication(student, job);
            logger.info("Application submitted successfully for job ID: {} by student ID: {}", id, student.getId());
            
            redirectAttributes.addFlashAttribute("successMessage", "Application submitted successfully!");
            return "redirect:/tracking";
        } catch (IllegalStateException e) {
            logger.error("IllegalStateException during application submission: {}", e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/jobs/" + id;
        } catch (Exception e) {
            logger.error("Unexpected error during application submission for job ID: {}", id, e);
            redirectAttributes.addFlashAttribute("errorMessage", "An error occurred: " + e.getMessage());
            return "redirect:/jobs/" + id;
        }
    }
}
