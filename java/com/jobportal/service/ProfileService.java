package com.jobportal.service;

import com.jobportal.model.AppUser;
import com.jobportal.model.StudentProfile;
import com.jobportal.repository.StudentProfileRepository;
import com.jobportal.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private static final Logger logger = LoggerFactory.getLogger(ProfileService.class);

    private final StudentProfileRepository profileRepository;
    private final UserRepository userRepository;

    public ProfileService(StudentProfileRepository profileRepository, UserRepository userRepository) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
    }

    /**
     * Finds or lazily creates a StudentProfile for the given user.
     */
    @Transactional
    public StudentProfile getProfile(AppUser user) {
        return profileRepository.findByUser(user).orElseGet(() -> {
            logger.info("Creating new StudentProfile for user ID: {}", user.getId());
            StudentProfile profile = new StudentProfile();
            profile.setUser(user);
            StudentProfile saved = profileRepository.save(profile);
            logger.info("Created StudentProfile with ID: {} for user ID: {}", saved.getId(), user.getId());
            return saved;
        });
    }

    /**
     * Updates the user's fullName and profile skills after validation.
     *
     * @throws IllegalArgumentException if fullName is not 1–100 chars or skills exceeds 500 chars
     */
    @Transactional
    public StudentProfile updateProfile(AppUser user, String fullName, String skills) {
        if (fullName == null || fullName.length() < 1 || fullName.length() > 100) {
            throw new IllegalArgumentException("Full name must be between 1 and 100 characters");
        }
        if (skills != null && skills.length() > 500) {
            throw new IllegalArgumentException("Skills must not exceed 500 characters");
        }

        user.setFullName(fullName);
        userRepository.save(user);

        StudentProfile profile = getProfile(user);
        profile.setSkills(skills);
        return profileRepository.save(profile);
    }

    /**
     * Associates a resume with the user's profile.
     */
    @Transactional
    public StudentProfile associateResume(AppUser user, String storePath, String fileName, String mimeType) {
        logger.info("Associating resume for user ID: {}, storePath: {}, fileName: {}", user.getId(), storePath, fileName);
        StudentProfile profile = getProfile(user);
        profile.setResumeStorePath(storePath);
        profile.setResumeFileName(fileName);
        profile.setResumeMimeType(mimeType);
        StudentProfile saved = profileRepository.save(profile);
        logger.info("Resume associated successfully. Profile ID: {}, resumeStorePath: {}", saved.getId(), saved.getResumeStorePath());
        return saved;
    }

    /**
     * Saves a student profile.
     */
    @Transactional
    public StudentProfile saveProfile(StudentProfile profile) {
        return profileRepository.save(profile);
    }
}
