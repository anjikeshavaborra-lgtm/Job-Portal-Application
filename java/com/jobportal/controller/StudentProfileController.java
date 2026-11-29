package com.jobportal.controller;

import com.jobportal.exception.InvalidResumeException;
import com.jobportal.model.AppUser;
import com.jobportal.model.Coordinates;
import com.jobportal.model.GeocodingResult;
import com.jobportal.model.StudentProfile;
import com.jobportal.service.ApiGateway;
import com.jobportal.service.FileStoreService;
import com.jobportal.service.ProfileService;
import com.jobportal.service.ResumeFile;
import com.jobportal.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Controller
public class StudentProfileController {

    private final ProfileService profileService;
    private final FileStoreService fileStoreService;
    private final UserService userService;
    private final ApiGateway apiGateway;

    public StudentProfileController(ProfileService profileService,
                                    FileStoreService fileStoreService,
                                    UserService userService,
                                    ApiGateway apiGateway) {
        this.profileService = profileService;
        this.fileStoreService = fileStoreService;
        this.userService = userService;
        this.apiGateway = apiGateway;
    }

    @GetMapping("/profile")
    public String getProfile(@AuthenticationPrincipal UserDetails userDetails, Model model) {
        AppUser user = userService.findByEmail(userDetails.getUsername());
        StudentProfile profile = profileService.getProfile(user);
        model.addAttribute("profile", profile);
        model.addAttribute("user", user);
        ProfileUpdateForm profileForm = new ProfileUpdateForm();
        profileForm.setFullName(user.getFullName());
        profileForm.setSkills(profile.getSkills());
        profileForm.setPreferredWorkLocation(profile.getPreferredWorkLocation());
        profileForm.setMaxCommuteDistance(profile.getMaxCommuteDistance());
        profileForm.setSmsNotificationsEnabled(user.isSmsNotificationsEnabled());
        model.addAttribute("profileForm", profileForm);
        return "student/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal UserDetails userDetails,
                                @Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult bindingResult,
                                Model model) {
        AppUser user = userService.findByEmail(userDetails.getUsername());
        if (bindingResult.hasErrors()) {
            StudentProfile profile = profileService.getProfile(user);
            model.addAttribute("profile", profile);
            model.addAttribute("user", user);
            return "student/profile";
        }
        try {
            profileService.updateProfile(user, form.getFullName(), form.getSkills());
            
            // Update SMS notification preference
            user.setSmsNotificationsEnabled(form.isSmsNotificationsEnabled());
            userService.saveUser(user);
            
            // Update location preferences
            StudentProfile profile = profileService.getProfile(user);
            profile.setPreferredWorkLocation(form.getPreferredWorkLocation());
            profile.setMaxCommuteDistance(form.getMaxCommuteDistance());
            
            // Geocode preferred work location if provided
            if (form.getPreferredWorkLocation() != null && !form.getPreferredWorkLocation().isEmpty()) {
                GeocodingResult result = apiGateway.geocodeAddress(form.getPreferredWorkLocation());
                if (result.isSuccess() && result.getCoordinates() != null) {
                    profile.setLocationLatitude(result.getCoordinates().getLatitude());
                    profile.setLocationLongitude(result.getCoordinates().getLongitude());
                }
            }
            
            profileService.saveProfile(profile);
            
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            StudentProfile profile = profileService.getProfile(user);
            model.addAttribute("profile", profile);
            model.addAttribute("user", user);
            return "student/profile";
        }
        return "redirect:/profile?success=true";
    }

    @PostMapping("/profile/resume/upload")
    public String uploadResume(@AuthenticationPrincipal UserDetails userDetails,
                               @RequestParam("file") MultipartFile file,
                               Model model) {
        AppUser user = userService.findByEmail(userDetails.getUsername());
        try {
            byte[] bytes = file.getBytes();
            String contentType = file.getContentType();
            String storePath = fileStoreService.save(bytes, contentType);
            profileService.associateResume(user, storePath, file.getOriginalFilename(), contentType);
        } catch (InvalidResumeException e) {
            model.addAttribute("resumeError", e.getMessage());
            StudentProfile profile = profileService.getProfile(user);
            model.addAttribute("profile", profile);
            model.addAttribute("user", user);
            return "student/profile";
        } catch (IOException e) {
            model.addAttribute("resumeError", "Failed to read uploaded file.");
            StudentProfile profile = profileService.getProfile(user);
            model.addAttribute("profile", profile);
            model.addAttribute("user", user);
            return "student/profile";
        }
        return "redirect:/profile?resumeSuccess=true";
    }

    @GetMapping("/profile/resume/download")
    public ResponseEntity<byte[]> downloadResume(@AuthenticationPrincipal UserDetails userDetails) {
        AppUser user = userService.findByEmail(userDetails.getUsername());
        StudentProfile profile = profileService.getProfile(user);
        String storePath = profile.getResumeStorePath();
        ResumeFile resumeFile = fileStoreService.retrieve(storePath);

        String fileName = profile.getResumeFileName() != null ? profile.getResumeFileName() : storePath;

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(resumeFile.mimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(resumeFile.bytes());
    }
}
