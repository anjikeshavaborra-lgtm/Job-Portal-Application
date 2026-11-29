package com.jobportal.service;

import com.jobportal.exception.EntityNotFoundException;
import com.jobportal.model.AppUser;
import com.jobportal.model.ExperienceLevel;
import com.jobportal.model.Job;
import com.jobportal.repository.ApplicationRepository;
import com.jobportal.repository.JobRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;

    public JobService(JobRepository jobRepository, ApplicationRepository applicationRepository) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
    }

    public Job createJob(AppUser employer, String title, String description, String requiredSkills,
                         String salaryRange, String location, String category,
                         ExperienceLevel experienceLevel) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title: must not be blank");
        }
        if (title.length() > 150) {
            throw new IllegalArgumentException("title: size must be between 1 and 150");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("description: must not be blank");
        }
        if (description.length() > 2000) {
            throw new IllegalArgumentException("description: size must be between 1 and 2000");
        }
        Job job = new Job();
        job.setEmployer(employer);
        job.setTitle(title);
        job.setDescription(description);
        job.setRequiredSkills(requiredSkills);
        job.setSalaryRange(salaryRange);
        job.setLocation(location);
        job.setCategory(category);
        job.setExperienceLevel(experienceLevel);
        job.setActive(true);
        return jobRepository.save(job);
    }

    public Job updateJob(Long jobId, AppUser authenticatedUser, String title, String description,
                         String requiredSkills, String salaryRange, String location,
                         String category, ExperienceLevel experienceLevel) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found with id: " + jobId));

        if (!job.getEmployer().getId().equals(authenticatedUser.getId())) {
            throw new AccessDeniedException("You do not have permission to update this job");
        }

        job.setTitle(title);
        job.setDescription(description);
        job.setRequiredSkills(requiredSkills);
        job.setSalaryRange(salaryRange);
        job.setLocation(location);
        job.setCategory(category);
        job.setExperienceLevel(experienceLevel);
        return jobRepository.save(job);
    }

    @Transactional
    public void deleteJob(Long jobId, AppUser authenticatedUser) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new EntityNotFoundException("Job not found with id: " + jobId));

        if (!job.getEmployer().getId().equals(authenticatedUser.getId())) {
            throw new AccessDeniedException("You do not have permission to delete this job");
        }

        applicationRepository.deleteByJob(job);
        jobRepository.delete(job);
    }

    public List<Job> findByEmployer(AppUser employer) {
        return jobRepository.findByEmployer(employer);
    }

    public Job findById(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Job not found with id: " + id));
    }

    public List<Job> searchJobs(String keyword, String category, String location,
                                ExperienceLevel experienceLevel) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword;
        String cat = (category == null || category.isBlank()) ? null : category;
        String loc = (location == null || location.isBlank()) ? null : location;
        return jobRepository.searchJobs(kw, cat, loc, experienceLevel);
    }

    public List<Job> findAllActive() {
        return jobRepository.findByActiveTrue();
    }
}
