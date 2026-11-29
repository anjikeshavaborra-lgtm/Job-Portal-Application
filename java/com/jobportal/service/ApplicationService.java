package com.jobportal.service;

import com.jobportal.exception.EntityNotFoundException;
import com.jobportal.model.Application;
import com.jobportal.model.ApplicationStatus;
import com.jobportal.model.AppUser;
import com.jobportal.model.Job;
import com.jobportal.model.StudentProfile;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.StudentProfileRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ApplicationService {

    private static final Logger logger = LoggerFactory.getLogger(ApplicationService.class);

    private final ApplicationRepository applicationRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final NotificationService notificationService;

    public ApplicationService(ApplicationRepository applicationRepository,
                               StudentProfileRepository studentProfileRepository,
                               NotificationService notificationService) {
        this.applicationRepository = applicationRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.notificationService = notificationService;
    }

    public Application submitApplication(AppUser student, Job job) {
        logger.info("Submitting application for student ID: {} to job ID: {}", student.getId(), job.getId());
        
        StudentProfile profile = studentProfileRepository.findByUser(student)
                .orElseThrow(() -> {
                    logger.error("No StudentProfile found for user ID: {}", student.getId());
                    return new IllegalStateException("Please upload a resume before applying.");
                });

        logger.info("Found StudentProfile ID: {} for user ID: {}", profile.getId(), student.getId());
        logger.info("Resume store path: {}", profile.getResumeStorePath());

        if (profile.getResumeStorePath() == null || profile.getResumeStorePath().isEmpty()) {
            logger.error("Resume store path is null or empty for user ID: {}", student.getId());
            throw new IllegalStateException("Please upload a resume before applying.");
        }

        boolean alreadyApplied = applicationRepository.existsByJobAndStudent(job, student);
        logger.info("Already applied check: {}", alreadyApplied);
        
        if (alreadyApplied) {
            logger.error("User ID: {} has already applied for job ID: {}", student.getId(), job.getId());
            throw new IllegalStateException("You have already applied for this job.");
        }

        Application application = new Application();
        application.setStudent(student);
        application.setJob(job);
        application.setStatus(ApplicationStatus.PENDING);
        application.setSubmittedAt(Instant.now());

        logger.info("Saving application to database...");
        Application saved = applicationRepository.save(application);
        logger.info("Application saved successfully with ID: {}", saved.getId());
        
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Application> getApplicationsByStudent(AppUser student) {
        return applicationRepository.findByStudent(student);
    }

    @Transactional(readOnly = true)
    public List<Application> getApplicationsByJob(Job job) {
        return applicationRepository.findByJob(job);
    }

    public Application updateStatus(Long applicationId, ApplicationStatus newStatus, AppUser authenticatedUser) {
        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new EntityNotFoundException("Application not found with id: " + applicationId));

        if (!application.getJob().getEmployer().getId().equals(authenticatedUser.getId())) {
            throw new AccessDeniedException("You are not authorized to update this application.");
        }

        application.setStatus(newStatus);
        Application saved = applicationRepository.save(application);
        
        // Send HTML email notification
        notificationService.sendStatusChangeEmail(saved);
        
        // Send SMS notification for SHORTLISTED or REJECTED status
        if (newStatus == ApplicationStatus.SHORTLISTED || newStatus == ApplicationStatus.REJECTED) {
            notificationService.sendApplicationStatusSms(saved);
        }
        
        return saved;
    }
}
