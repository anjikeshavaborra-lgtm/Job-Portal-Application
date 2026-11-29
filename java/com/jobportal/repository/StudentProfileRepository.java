package com.jobportal.repository;

import com.jobportal.model.AppUser;
import com.jobportal.model.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUser(AppUser user);
}
