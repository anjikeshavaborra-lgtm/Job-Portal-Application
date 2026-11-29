package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.model.ApplicationStatus;
import com.jobportal.model.Job;
import com.jobportal.service.ApplicationService;
import com.jobportal.service.JobService;
import com.jobportal.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/employer/jobs")
public class EmployerJobController {

    private final JobService jobService;
    private final UserService userService;
    private final ApplicationService applicationService;

    public EmployerJobController(JobService jobService, UserService userService,
                                  ApplicationService applicationService) {
        this.jobService = jobService;
        this.userService = userService;
        this.applicationService = applicationService;
    }

    @GetMapping
    public String listJobs(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        List<Job> jobs = jobService.findByEmployer(employer);
        model.addAttribute("jobs", jobs);
        model.addAttribute("jobForm", new JobForm());
        return "employer/jobs";
    }

    @PostMapping
    public String createJob(@AuthenticationPrincipal UserDetails userDetails,
                            @Valid @ModelAttribute("jobForm") JobForm form,
                            BindingResult bindingResult,
                            Model model) {
        if (bindingResult.hasErrors()) {
            AppUser employer = userService.findByEmail(userDetails.getUsername());
            model.addAttribute("jobs", jobService.findByEmployer(employer));
            return "employer/jobs";
        }
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        jobService.createJob(employer, form.getTitle(), form.getDescription(),
                form.getRequiredSkills(), form.getSalaryRange(), form.getLocation(),
                form.getCategory(), form.getExperienceLevel());
        return "redirect:/employer/jobs";
    }

    @GetMapping("/{id}/edit")
    public String editJobForm(@PathVariable Long id,
                              @AuthenticationPrincipal UserDetails userDetails,
                              Model model) {
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        Job job = jobService.findById(id);
        JobForm form = new JobForm();
        form.setTitle(job.getTitle());
        form.setDescription(job.getDescription());
        form.setRequiredSkills(job.getRequiredSkills());
        form.setSalaryRange(job.getSalaryRange());
        form.setLocation(job.getLocation());
        form.setCategory(job.getCategory());
        form.setExperienceLevel(job.getExperienceLevel());
        model.addAttribute("jobForm", form);
        model.addAttribute("jobId", id);
        return "employer/job-form";
    }

    @PostMapping("/{id}/edit")
    public String updateJob(@PathVariable Long id,
                            @AuthenticationPrincipal UserDetails userDetails,
                            @Valid @ModelAttribute("jobForm") JobForm form,
                            BindingResult bindingResult,
                            Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("jobId", id);
            return "employer/job-form";
        }
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        jobService.updateJob(id, employer, form.getTitle(), form.getDescription(),
                form.getRequiredSkills(), form.getSalaryRange(), form.getLocation(),
                form.getCategory(), form.getExperienceLevel());
        return "redirect:/employer/jobs";
    }

    @PostMapping("/{id}/delete")
    public String deleteJob(@PathVariable Long id,
                            @AuthenticationPrincipal UserDetails userDetails) {
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        jobService.deleteJob(id, employer);
        return "redirect:/employer/jobs";
    }

    @GetMapping("/{id}/applicants")
    public String listApplicants(@PathVariable Long id,
                                  @AuthenticationPrincipal UserDetails userDetails,
                                  Model model) {
        AppUser employer = userService.findByEmail(userDetails.getUsername());
        Job job = jobService.findById(id);
        model.addAttribute("job", job);
        model.addAttribute("applications", applicationService.getApplicationsByJob(job));
        model.addAttribute("statuses", ApplicationStatus.values());
        return "employer/applicants";
    }
}
