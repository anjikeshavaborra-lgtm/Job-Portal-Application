package com.jobportal.repository;

import com.jobportal.model.AppUser;
import com.jobportal.model.Application;
import com.jobportal.model.ApplicationStatus;
import com.jobportal.model.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByStudent(AppUser student);
    List<Application> findByJob(Job job);
    boolean existsByJobAndStudent(Job job, AppUser student);
    void deleteByJob(Job job);

    long countByStudent(AppUser student);
    long countByStudentAndStatus(AppUser student, ApplicationStatus status);
    long countByJobEmployer(AppUser employer);
    long countByJobEmployerAndStatus(AppUser employer, ApplicationStatus status);
}
