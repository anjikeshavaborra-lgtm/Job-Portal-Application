package com.jobportal.controller;

import com.jobportal.model.AppUser;
import com.jobportal.model.Coordinates;
import com.jobportal.model.ExperienceLevel;
import com.jobportal.model.Job;
import com.jobportal.service.JobService;
import com.jobportal.service.MapsService;
import com.jobportal.service.UserService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class JobController {

    // Show home page at root URL
    @GetMapping("/")
    public String home() {
        return "common/home";
    }


    private final JobService jobService;
    private final MapsService mapsService;
    private final UserService userService;

    public JobController(JobService jobService, MapsService mapsService, UserService userService) {
        this.jobService = jobService;
        this.mapsService = mapsService;
        this.userService = userService;
    }

    @GetMapping("/jobs")
    public String listJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) ExperienceLevel experienceLevel,
            @RequestParam(required = false) Double maxDistance,
            Authentication authentication,
            Model model) {

        boolean hasFilters = (keyword != null && !keyword.isBlank())
                || (category != null && !category.isBlank())
                || (location != null && !location.isBlank())
                || experienceLevel != null
                || maxDistance != null;

        List<Job> jobs = hasFilters
                ? jobService.searchJobs(keyword, category, location, experienceLevel)
                : jobService.findAllActive();

        // Apply distance filter if user is authenticated and has location
        if (authentication != null && maxDistance != null && maxDistance > 0) {
            AppUser user = userService.findByEmail(authentication.getName());
            if (user != null && user.getProfile() != null 
                    && user.getProfile().getLocationLatitude() != null 
                    && user.getProfile().getLocationLongitude() != null) {
                
                Coordinates userCoordinates = new Coordinates(
                        user.getProfile().getLocationLatitude(),
                        user.getProfile().getLocationLongitude()
                );
                
                jobs = mapsService.filterJobsByDistance(jobs, userCoordinates, maxDistance);
            }
        }

        // Calculate distances for display
        Map<Long, Double> jobDistances = new HashMap<>();
        if (authentication != null) {
            AppUser user = userService.findByEmail(authentication.getName());
            if (user != null && user.getProfile() != null 
                    && user.getProfile().getLocationLatitude() != null 
                    && user.getProfile().getLocationLongitude() != null) {
                
                Coordinates userCoordinates = new Coordinates(
                        user.getProfile().getLocationLatitude(),
                        user.getProfile().getLocationLongitude()
                );
                
                for (Job job : jobs) {
                    Double distance = mapsService.calculateDistanceToJob(userCoordinates, job);
                    if (distance != null) {
                        jobDistances.put(job.getId(), distance);
                    }
                }
            }
        }

        model.addAttribute("jobs", jobs);
        model.addAttribute("jobDistances", jobDistances);
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("location", location);
        model.addAttribute("experienceLevel", experienceLevel);
        model.addAttribute("maxDistance", maxDistance);
        model.addAttribute("experienceLevels", ExperienceLevel.values());

        return "common/job-list";
    }

    @GetMapping("/jobs/{id}")
    public String jobDetail(@PathVariable Long id, Authentication authentication, Model model) {
        Job job = jobService.findById(id);
        model.addAttribute("job", job);
        
        // Calculate distance if user is authenticated
        if (authentication != null) {
            AppUser user = userService.findByEmail(authentication.getName());
            if (user != null && user.getProfile() != null 
                    && user.getProfile().getLocationLatitude() != null 
                    && user.getProfile().getLocationLongitude() != null) {
                
                Coordinates userCoordinates = new Coordinates(
                        user.getProfile().getLocationLatitude(),
                        user.getProfile().getLocationLongitude()
                );
                
                Double distance = mapsService.calculateDistanceToJob(userCoordinates, job);
                model.addAttribute("distance", distance);
            }
        }
        
        // Generate map embed URL
        String mapUrl = mapsService.generateMapEmbedUrl(job);
        model.addAttribute("mapUrl", mapUrl);
        
        return "common/job-detail";
    }
}
