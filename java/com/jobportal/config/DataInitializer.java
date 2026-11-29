package com.jobportal.config;

import com.jobportal.model.*;
import com.jobportal.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;

/**
 * Automatically loads sample data when the application starts.
 * This ensures the database always has test data available.
 */
@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    @Bean
    public CommandLineRunner initData(
            UserRepository userRepository,
            JobRepository jobRepository,
            JobLocationRepository jobLocationRepository,
            BCryptPasswordEncoder passwordEncoder) {
        
        return args -> {
            // Check if data already exists
            if (jobRepository.count() > 0) {
                logger.info("Sample data already exists. Skipping initialization.");
                return;
            }

            logger.info("Loading sample data...");

            // Create employer user
            AppUser employer = new AppUser();
            employer.setEmail("employer@techcorp.com");
            employer.setPasswordHash(passwordEncoder.encode("password"));
            employer.setFullName("Tech Corp HR");
            employer.setRole(Role.EMPLOYER);
            employer.setEmailVerified(true);
            employer.setEmailVerifiedAt(LocalDateTime.now());
            employer = userRepository.save(employer);

            // Create student user
            AppUser student = new AppUser();
            student.setEmail("student@university.edu");
            student.setPasswordHash(passwordEncoder.encode("password"));
            student.setFullName("John Student");
            student.setRole(Role.STUDENT);
            student.setEmailVerified(true);
            student.setEmailVerifiedAt(LocalDateTime.now());
            student = userRepository.save(student);

            // Create sample jobs
            createJob(jobRepository, jobLocationRepository, employer, 
                "Software Engineer", "Technology", "Bangalore, India",
                "Design, develop, and maintain software applications", 
                "Java, Spring Boot, REST APIs", "50000-80000", 
                ExperienceLevel.MID, 12.9716, 77.5946);

            createJob(jobRepository, jobLocationRepository, employer,
                "Frontend Developer", "Technology", "Mumbai, India",
                "Build responsive web applications using modern frameworks", 
                "React, JavaScript, CSS, HTML", "40000-60000", 
                ExperienceLevel.ENTRY, 19.0760, 72.8777);

            createJob(jobRepository, jobLocationRepository, employer,
                "Data Scientist", "Analytics", "Hyderabad, India",
                "Analyze data and build machine learning models", 
                "Python, Machine Learning, SQL", "60000-100000", 
                ExperienceLevel.SENIOR, 17.3850, 78.4867);

            createJob(jobRepository, jobLocationRepository, employer,
                "DevOps Engineer", "Technology", "Pune, India",
                "Manage CI/CD pipelines and cloud infrastructure", 
                "Docker, Kubernetes, AWS, Jenkins", "55000-85000", 
                ExperienceLevel.MID, 18.5204, 73.8567);

            createJob(jobRepository, jobLocationRepository, employer,
                "Product Manager", "Management", "Delhi, India",
                "Define product strategy and roadmap", 
                "Product Management, Agile, Communication", "70000-120000", 
                ExperienceLevel.SENIOR, 28.7041, 77.1025);

            createJob(jobRepository, jobLocationRepository, employer,
                "UI/UX Designer", "Design", "Bangalore, India",
                "Create user-centered designs for web and mobile", 
                "Figma, Adobe XD, User Research", "45000-70000", 
                ExperienceLevel.MID, 12.9716, 77.5946);

            createJob(jobRepository, jobLocationRepository, employer,
                "Backend Developer", "Technology", "Chennai, India",
                "Develop scalable backend services and APIs", 
                "Node.js, MongoDB, Express, REST", "50000-75000", 
                ExperienceLevel.MID, 13.0827, 80.2707);

            createJob(jobRepository, jobLocationRepository, employer,
                "QA Engineer", "Quality Assurance", "Bangalore, India",
                "Test software applications and ensure quality", 
                "Selenium, JUnit, Test Automation", "35000-55000", 
                ExperienceLevel.ENTRY, 12.9716, 77.5946);

            createJob(jobRepository, jobLocationRepository, employer,
                "Mobile Developer", "Technology", "Gurgaon, India",
                "Build native mobile applications for iOS and Android", 
                "React Native, Flutter, Mobile Development", "55000-90000", 
                ExperienceLevel.MID, 28.4595, 77.0266);

            createJob(jobRepository, jobLocationRepository, employer,
                "Business Analyst", "Analytics", "Mumbai, India",
                "Analyze business requirements and processes", 
                "Business Analysis, SQL, Excel, Communication", "45000-70000", 
                ExperienceLevel.MID, 19.0760, 72.8777);

            createJob(jobRepository, jobLocationRepository, employer,
                "Cloud Architect", "Technology", "Bangalore, India",
                "Design and implement cloud solutions", 
                "AWS, Azure, Cloud Architecture, Microservices", "80000-130000", 
                ExperienceLevel.SENIOR, 12.9716, 77.5946);

            createJob(jobRepository, jobLocationRepository, employer,
                "Marketing Manager", "Marketing", "Delhi, India",
                "Develop and execute marketing strategies", 
                "Digital Marketing, SEO, Content Strategy", "50000-80000", 
                ExperienceLevel.MID, 28.7041, 77.1025);

            long jobCount = jobRepository.count();
            logger.info("Sample data loaded successfully! Created {} jobs and 2 users.", jobCount);
            logger.info("Test users - Employer: employer@techcorp.com, Student: student@university.edu (password: password)");
        };
    }

    private void createJob(JobRepository jobRepository, JobLocationRepository jobLocationRepository,
                          AppUser employer, String title, String category, String location,
                          String description, String skills, String salaryRange,
                          ExperienceLevel experienceLevel, double latitude, double longitude) {
        // Create job
        Job job = new Job();
        job.setEmployer(employer);
        job.setTitle(title);
        job.setCategory(category);
        job.setLocation(location);
        job.setDescription(description);
        job.setRequiredSkills(skills);
        job.setSalaryRange(salaryRange);
        job.setExperienceLevel(experienceLevel);
        job.setActive(true);
        job = jobRepository.save(job);

        // Create job location
        JobLocation jobLocation = new JobLocation();
        jobLocation.setJob(job);
        jobLocation.setAddress(location);
        jobLocation.setLatitude(latitude);
        jobLocation.setLongitude(longitude);
        jobLocation.setGeocodingFailed(false);
        jobLocation.setGeocodedAt(LocalDateTime.now());
        jobLocationRepository.save(jobLocation);
    }
}
